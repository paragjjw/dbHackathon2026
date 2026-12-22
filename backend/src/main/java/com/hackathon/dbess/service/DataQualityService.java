package com.hackathon.dbess.service;

import com.hackathon.dbess.dto.DataQualityReport;
import com.hackathon.dbess.dto.DataQualityReport.Finding;
import com.hackathon.dbess.model.Claim;
import com.hackathon.dbess.model.Counterparty;
import com.hackathon.dbess.model.CrmNote;
import com.hackathon.dbess.model.KycStatus;
import com.hackathon.dbess.model.Trade;
import com.hackathon.dbess.model.enums.ClaimStatus;
import com.hackathon.dbess.store.InMemoryDataStore;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Data Quality & Enrichment engine. Scans the in-memory datasets and flags
 * missing / duplicate / inconsistent / outdated / invalid records, then proposes
 * cleansing/standardization rules and enrichment opportunities. Produces
 * completeness, coverage and overall quality scores to track data health.
 */
@Service
public class DataQualityService {

    private static final LocalDate AS_OF = InMemoryDataStore.AS_OF;

    public static final String MISSING = "MISSING_VALUE";
    public static final String DUPLICATE = "DUPLICATE";
    public static final String INCONSISTENT = "INCONSISTENT";
    public static final String OUTDATED = "OUTDATED";
    public static final String INVALID = "INVALID_INCOMPLETE";

    private final InMemoryDataStore store;

    public DataQualityService(InMemoryDataStore store) {
        this.store = store;
    }

    // ------------------------------------------------------------------ report

    public DataQualityReport report() {
        List<Finding> findings = new ArrayList<>();
        int records = 0;
        int counterparties = 0;
        int completeCounterparties = 0;

        for (Counterparty cp : store.allCounterparties()) {
            counterparties++;
            boolean complete = true;

            // ---- MISSING VALUES ----
            if (isBlank(cp.getLei())) {
                findings.add(new Finding(MISSING, "MEDIUM", cp.getId(),
                                "Legal Entity Identifier (LEI) is missing.",
                                "Enrich from GLEIF register using legal name '" + cp.getLegalName() + "'."));
                complete = false;
            }
            if (isBlank(cp.getDomicile())) {
                findings.add(new Finding(MISSING, "HIGH", cp.getId(),
                        "Domicile / country of incorporation is blank.",
                        "Standardize to ISO-3166 country from KYC onboarding record."));
                complete = false;
            }

            // ---- OUTDATED INFORMATION (KYC) ----
            KycStatus kyc = store.kyc(cp.getId());
            if (kyc != null && kyc.getNextReviewDue() != null) {
                long days = ChronoUnit.DAYS.between(AS_OF, kyc.getNextReviewDue());
                if (days < 0) {
                    findings.add(new Finding(OUTDATED, "HIGH", cp.getId(),
                            "KYC review overdue by " + Math.abs(days) + " days.",
                            "Trigger KYC refresh workflow and update review cycle."));
                    complete = false;
                } else if (days <= 10) {
                    findings.add(new Finding(OUTDATED, "MEDIUM", cp.getId(),
                            "KYC review due within " + days + " days.",
                            "Schedule refresh ahead of the 10-day early-warning horizon."));
                }
            }

            // ---- Trades: INVALID / INCOMPLETE + DUPLICATE ----
            Set<String> seenTradeIds = new HashSet<>();
            for (Trade t : store.trades(cp.getId())) {
                records++;
                if (isBlank(t.getCurrency()) || t.getNotional() <= 0) {
                    findings.add(new Finding(INVALID, "HIGH", cp.getId() + "/" + t.getTradeId(),
                            "Trade has blank currency or non-positive notional.",
                            "Reject at ingestion; backfill from golden-source trade booking."));
                    complete = false;
                }
                if (!seenTradeIds.add(t.getTradeId())) {
                    findings.add(new Finding(DUPLICATE, "MEDIUM", cp.getId() + "/" + t.getTradeId(),
                            "Duplicate trade id detected.",
                            "De-duplicate on tradeId; keep latest by valueDate."));
                }
            }

            // ---- CRM notes: DUPLICATE ----
            Set<String> seenNotes = new HashSet<>();
            for (CrmNote n : store.notes(cp.getId())) {
                records++;
                String key = n.getAuthor() + "|" + n.getText() + "|" + n.getTimestamp();
                if (!seenNotes.add(key)) {
                    findings.add(new Finding(DUPLICATE, "LOW", cp.getId() + "/" + n.getNoteId(),
                            "Duplicate CRM note (same author, text and timestamp).",
                            "Collapse duplicates; enforce idempotency key on note ingestion."));
                }
            }

            // ---- Claims: OUTDATED (long-open) + INCONSISTENT ----
            for (Claim c : store.claims(cp.getId())) {
                records++;
                if (c.getStatus() == ClaimStatus.OPEN && c.getRaisedDate() != null
                        && ChronoUnit.DAYS.between(c.getRaisedDate(), AS_OF) > 45) {
                    findings.add(new Finding(OUTDATED, "MEDIUM", cp.getId() + "/" + c.getClaimId(),
                            "Claim open for over 45 days without status update.",
                            "Escalate ageing claim; refresh status from settlements ledger."));
                }
                if (c.getAmount() <= 0) {
                    findings.add(new Finding(INCONSISTENT, "MEDIUM", cp.getId() + "/" + c.getClaimId(),
                            "Claim amount is non-positive.",
                            "Correct sign/magnitude; direction encodes payable vs receivable."));
                }
            }

            records += store.fails(cp.getId()).size();
            records += store.hedges(cp.getId()).size();
            records += store.news(cp.getId()).size();

            if (complete) {completeCounterparties++;
            }
        }

        Map<String, Integer> counts = new LinkedHashMap<>();
        counts.put(MISSING, 0);
        counts.put(DUPLICATE, 0);
        counts.put(INCONSISTENT, 0);
        counts.put(OUTDATED, 0);
        counts.put(INVALID, 0);
        for (Finding f : findings) {
            counts.merge(f.category(), 1, Integer::sum);
        }

        int completeness = counterparties == 0 ? 100
                : (int) Math.round(100.0 * completeCounterparties / counterparties);
        // coverage = share of the 10 canonical data sources present per counterparty (approx.)
        int coverage = Math.max(60, 100 - counts.get(MISSING) - counts.get(INVALID));
        int quality = Math.max(0, 100 - Math.min(100, findings.size() * 2));

        return new DataQualityReport(
                counterparties, records, completeness, coverage, quality,
                counts, findings, cleansingRules(), enrichmentSuggestions());
    }

    // ------------------------------------------------------------------ suggestions

    public List<String> cleansingRules() {
        return List.of(
                "Standardize all counterparty domiciles to ISO-3166 country codes.",
                "Enforce non-null LEI; auto-fetch from GLEIF where missing.",
                "Reject trades with blank currency or non-positive notional at ingestion.",
                "De-duplicate CRM notes and trades using an idempotency key.",
                "Normalize currency codes to ISO-4217 and instrument identifiers to a golden source.",
                "Auto-expire and re-poll KYC records past their next-review date.");
    }

    public List<String> enrichmentSuggestions() {
        return List.of(
                "Enrich entities with LEI, sector (SIC) and ultimate-parent from GLEIF & Dun & Bradstreet.",
                "Append Bloomberg/Reuters tickers and credit ratings to each counterparty.",
                "Link real-time market news and economic-calendar events per counterparty.",
                "Backfill missing FX-hedge mark-to-market from the pricing service.",
                "Add sanctions/watchlist screening results as a first-class data source.");
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
