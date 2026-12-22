package com.hackathon.dbess.service;

import com.hackathon.dbess.dto.*;
import com.hackathon.dbess.event.RiskEventPublisher;
import com.hackathon.dbess.model.*;
import com.hackathon.dbess.model.enums.*;
import com.hackathon.dbess.store.InMemoryDataStore;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Application facade over the shared intelligence engine. Assembles the Ops and RM
 *  * views and owns the close-the-loop mutation (meeting outcome -> note + status +
 *  * recompute + live push) and the live-fail simulation.
 *  */
@Service
public class IntelligenceService {
         /** The dbLens "10 data sources" badge. */
    public static final List<String> DATA_SOURCES = List.of(
            "Trades", "Settlements","Penalties","Claims","CRM",
            "KYC","Payments","News","FX Hedges","Sanctions/Watchlist");
    /** The 10-week / 10-day-ahead early-warning horizon. */
    public static final int WATCHLIST_SIZE = 10;
    private static final int SPARKLINE_WEEKS = 10;
    private static final LocalDate AS_OF = InMemoryDataStore.AS_OF;
    private final InMemoryDataStore store;
    private final RiskScoringService scoring;
    private final AnomalyDetectionService anomalies;
    private final NlgSummaryService nlg;
    private final RiskEventPublisher publisher;

    public IntelligenceService(InMemoryDataStore store, RiskScoringService scoring,
                               AnomalyDetectionService anomalies, NlgSummaryService nlg,
                               RiskEventPublisher publisher) {
        this.store = store;
        this.scoring = scoring;
        this.anomalies = anomalies;
        this.nlg = nlg;
        this.publisher = publisher;
    }

// ------------------------------------------------------------------ watchlist
    public List<WatchlistRow> top10Watchlist() {
        List<RiskScore> ranked = scoring.allScoresRanked();
        List<WatchlistRow> rows = new ArrayList<>();
        int rank = 1;
        for (RiskScore rs : ranked) {
            if (rank > WATCHLIST_SIZE) break;
            rows.add(toRow(rank++, rs));
        }
        return rows;
    }

    /** Full watchlist — every counterparty, highest settlement risk first. */
    public List<WatchlistRow> allWatchlist() {
        List<RiskScore> ranked = scoring.allScoresRanked();
        List<WatchlistRow> rows = new ArrayList<>();
        int rank = 1;
        for (RiskScore rs : ranked) {
            rows.add(toRow(rank++, rs));
        }
        return rows;
    }

    private WatchlistRow toRow(int rank, RiskScore rs) {
        Counterparty cp = store.counterparty(rs.getCounterpartyId());
        return new WatchlistRow(
                rank, cp.getId(), cp.getLegalName(), cp.getType().name(), cp.getRelationshipManager(),
                rs.getSettlementRiskScore(), rs.getRiskTier().name(), rs.getRelationshipHealthScore(),
                rs.getTrend().name(), rs.getPrimaryRootCause(), rs.getTotalCost90d(),
                rs.getNetBalance(), rs.getNetBalanceDirection(),
                failSparkline(cp.getId()), rs.getUrgentFlags(), cp.getResolutionStatus(), rs);
    }

// ----------------------------------------report card

    public ReportCard reportCard(String id) {
        Counterparty cp = store.counterparty(id);
        RiskScore rs = scoring.score(id);
        List<SettlementFail> recent = store.fails(id).stream()
                .sorted(Comparator.comparing(SettlementFail::getFailDate).reversed())
                .collect(Collectors.toList());
        List<Trade> failedTrades = store.trades(id).stream()
                .filter(t -> t.getStatus() == TradeStatus.FAILED)
                .sorted(Comparator.comparing(Trade::getValueDate).reversed())
                .collect(Collectors.toList());
        List<Claim> claims = store.claims(id).stream()
                .sorted(Comparator.comparing(Claim::getRaisedDate).reversed())
                        .collect(Collectors.toList());
        Map<String, Long> rootCause = store.fails(id).stream()
                .filter(f -> within(f.getFailDate(), 90))
                .collect(Collectors.groupingBy(f -> f.getReason().name(), Collectors.counting()));
        return new ReportCard(cp, rs, recent, failedTrades, claims, rootCause, failSparkline(id),
                anomalies.detect(id), nlg.opsNarrative(id), nlg.provider(), DATA_SOURCES.size());
    }

    // ------------------------------------------------------------------ rm brief

    public RmBrief rmBrief(String id) {
        Counterparty cp = store.counterparty(id);
        RiskScore rs = scoring.score(id);
        List<CrmNote> notes = store.notes(id).stream().sorted(Comparator.comparing(CrmNote::getTimestamp).reversed())
                .limit(5)
                .collect(Collectors.toList());
        List<Investment> investments = store.investments(id);
        double grossClaimExposure = store.claims(id).stream()
                .mapToDouble(Claim::getAmount).sum();
        double totalInvestmentValue = investments.stream()
                .mapToDouble(Investment::getMarketValue).sum();
        return new RmBrief(cp, "Tomorrow 10:00 AM", rs, rs.getUrgentFlags(), nlg.rmNarrative(id),
                nlg.nextBestActions(id), nlg.crossSellHighlight(id),
                notes, store.hedges(id), investments, grossClaimExposure, totalInvestmentValue,
                DATA_SOURCES, nlg.provider());
    }

    // ------------------------------------------------------------------ ai summary

    public String aiSummary(String id, Audience audience) {
        return nlg.summarize(id, audience);
    }

    public String aiProvider() {
        return nlg.provider();
    }

    // ------------------------------------------------------------------ close the loop

    public MeetingOutcomeResponse logMeetingOutcome(String id, MeetingOutcomeRequest req) {
        // 1. append a CRM note
        CrmNote note = CrmNote.builder()
                .noteId(store.nextId("N"))
                        .counterpartyId(id)
                        .timestamp(LocalDateTime.now())
                        .author(req.rmName())
                        .text(req.actionTaken() + " — " + req.summary() + " (pending resolution)")
                        .sentiment(NewsSentiment.POSITIVE)
                        .build();
        store.addCrmNote(note);

        // 2. record the outcome + flip resolution status
        MeetingOutcome outcome = MeetingOutcome.builder()
                .outcomeId(store.nextId("MO"))
                .counterpartyId(id)
                .rmName(req.rmName())
                .summary(req.summary())
                .actionTaken(req.actionTaken())
                .loggedAt(LocalDateTime.now())
                .build();
        store.addMeetingOutcome(outcome);
        store.setResolutionStatus(id, ResolutionStatus.IN_PROGRESS);

        // link the outcome to a scheduled (past) meeting when provided
        if (req.meetingId() != null && !req.meetingId().isBlank()) {
            store.markMeetingLogged(req.meetingId(), req.actionTaken() + " — " + req.summary());
        }

        // 3. mark the most recent open fail as being worked (helps the score/trend move)
        store.fails(id).stream()
                .filter(f -> !f.isResolved())
                .max(Comparator.comparing(SettlementFail::getFailDate))
                .ifPresent(f -> f.setResolved(true));
        // 4. recompute risk on the mutated store
                RiskScore updated = scoring.score(id);

        // 5. push the live update to connected Ops dashboards
        publisher.publish("risk-updated", Map.of(
                "counterpartyId", id,
                "resolutionStatus", ResolutionStatus.IN_PROGRESS,
                "settlementRiskScore", updated.getSettlementRiskScore(),
                "relationshipHealthScore", updated.getRelationshipHealthScore(),
                "note", note.getText()));

        return new MeetingOutcomeResponse(id, outcome.getOutcomeId(), note,
                ResolutionStatus.IN_PROGRESS, updated);
    }

// ------------------------------------------------------------------ simulate live fail

    public SettlementFail simulateFail(SimulateFailRequest req) {
        String id = req.counterpartyId() != null ? req.counterpartyId() : InMemoryDataStore.MERIDIAN_ID;
        if (!store.exists(id)) {
            throw new IllegalArgumentException("Unknown counterparty: " + id);
        }
        FailReason reason = req.reason() != null ? req.reason() : FailReason.SSI_MISMATCH;
        double notional = req.notional() != null ? req.notional() : 8_000_000d;
        double penalty = req.penaltyCost() != null ? req.penaltyCost() : 5_000d;

        SettlementFail fail = SettlementFail.builder()
                .failId(store.nextId("F"))
                .counterpartyId(id)
                .tradeId(store.nextId("T"))
                .failDate(AS_OF)
                .reason(reason)
                .notional(notional)
                .penaltyCost(penalty)
                .resolved(false)
                .build();
        store.addSettlementFail(fail);

        RiskScore updated = scoring.score(id);
        Counterparty cp = store.counterparty(id);
        publisher.publish("new-fail", Map.of(
                "counterpartyId", id,
                "name", cp.getLegalName(),
                "reason", reason.name(),
                "plainEnglish", String.format("New %s on a $%,.0f trade with %s just failed to settle.",
                        reason.getDescription(), notional, cp.getLegalName()),
                "settlementRiskScore", updated.getSettlementRiskScore(),
                "trend", updated.getTrend().name()));
        return fail;
    }

    // ------------------------------------------------------------------ helpers

    private List<Integer> failSparkline(String id) {
        int[] weeks = new int[SPARKLINE_WEEKS];
        for (SettlementFail f : store.fails(id)) {
            long days = ChronoUnit.DAYS.between(f.getFailDate(), AS_OF);
            if (days < 0) continue;
            int bucket = (int) (days / 7);
            if (bucket < SPARKLINE_WEEKS) {
                weeks[SPARKLINE_WEEKS - 1 - bucket]++; // oldest -> newest
            }
        }
        List<Integer> out = new ArrayList<>(SPARKLINE_WEEKS);
        for (int w : weeks) out.add(w);
        return out;
    }

    private boolean within(LocalDate date, int days) {
        long d = ChronoUnit.DAYS.between(date, AS_OF);
        return d >= 0 && d <= days;
    }
}
