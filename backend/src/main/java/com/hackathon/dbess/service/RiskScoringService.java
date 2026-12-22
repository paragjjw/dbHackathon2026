package com.hackathon.dbess.service;

import com.hackathon.dbess.model.*;
import com.hackathon.dbess.model.enums.*;
import com.hackathon.dbess.store.InMemoryDataStore;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Deterministic, explainable risk scoring engine.
 * <p>
 * Produces a 1-10 settlement risk score and a 1-10 relationship health score,
 * each backed by a transparent 10-factor breakdown. The seeded Meridian
 * (MER-4471) data reproduces the spec numbers exactly:
 * settlement 7/10 (HIGH), relationship 5/10, $29,700 cost, -$5,500 net,
 * WORSENING trend, root cause SSI_MISMATCH.
 */
@Service
        public class RiskScoringService {

            private final InMemoryDataStore store;
            private static final LocalDate AS_OF = InMemoryDataStore.AS_OF;

            public RiskScoringService(InMemoryDataStore store) {
                this.store = store;
            }

            public RiskScore score(String counterpartyId) {
                Counterparty cp = store.counterparty(counterpartyId);
                if (cp == null) {
                    throw new IllegalArgumentException("Unknown counterparty: " + counterpartyId);
                }

                List<SettlementFail> allFails = store.fails(counterpartyId);
                // Resolved fails (e.g. remediated after a logged meeting outcome) no longer
                // drive the live risk score — this is what makes the close-the-loop feedback
                // actually move the score. Initially nothing is resolved, so seeded numbers hold.
                List<SettlementFail> fails = allFails.stream()
                        .filter(f -> !f.isResolved())
                        .collect(Collectors.toList());
                List<Claim> claims = store.claims(counterpartyId);
                List<CrmNote> notes = store.notes(counterpartyId);
                List<MarketNews> news = store.news(counterpartyId);
                KycStatus kyc = store.kyc(counterpartyId);

                // ---- raw metrics --------------------------------------------------
                long fails90 = fails.stream().filter(f -> within(f.getFailDate(), 90)).count();
                long fails30 = fails.stream().filter(f -> within(f.getFailDate(), 30)).count();
                long failsPrev30 = fails.stream()
                        .filter(f -> daysAgo(f.getFailDate()) > 30 && daysAgo(f.getFailDate()) <= 60).count();
                long tradesTotal = Math.max(store.trades(counterpartyId).size(), 1);
                double failRate = (double) fails90 / tradesTotal;

                Map<FailReason, Long> reason90 = fails.stream().filter(f -> within(f.getFailDate(), 90))
                        .collect(Collectors.groupingBy(SettlementFail::getReason, Collectors.counting()));
                FailReason dominant = reason90.entrySet().stream()
                        .max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
                long dominant30 = fails.stream()
                                .filter(f -> within(f.getFailDate(), 30) && f.getReason() == dominant).count();

                double cost90 = fails.stream().filter(f -> within(f.getFailDate(), 90))
                        .mapToDouble(SettlementFail::getPenaltyCost).sum();

                double receivable = claims.stream().filter(c -> c.getDirection() == ClaimDirection.RECEIVABLE)
                        .mapToDouble(Claim::getAmount).sum();
                double payable = claims.stream().filter(c -> c.getDirection() == ClaimDirection.PAYABLE)
                        .mapToDouble(Claim::getAmount).sum();
                double netBalance = receivable - payable;

                long paymentIssues = fails.stream().filter(f -> within(f.getFailDate(), 90))
                        .filter(f -> f.getReason() == FailReason.INSUFFICIENT_FUNDS
                                || f.getReason() == FailReason.LATE_CONFIRMATION).count();

                long news90 = news.stream().filter(n -> within(n.getDate(), 90)).count();
                long newsNeg = news.stream().filter(n -> within(n.getDate(), 90))
                        .filter(n -> n.getSentiment() == NewsSentiment.NEGATIVE).count();
                long newsPos = news.stream().filter(n -> within(n.getDate(), 90))
                        .filter(n -> n.getSentiment() == NewsSentiment.POSITIVE).count();

                Trend trend = fails30 > failsPrev30 ? Trend.WORSENING
                        : fails30 < failsPrev30 ? Trend.IMPROVING : Trend.STABLE;

                // ---- 10 settlement-risk factors ----------------------------------
                        List<RiskFactor> sf = new ArrayList<>();
                sf.add(factor("Settlement Fail Rate", "Settlements", clamp(failRate * 25), 15,
                        String.format("%d fails across %d trades (%.0f%% fail rate).", fails90, tradesTotal, failRate * 100)));
                sf.add(factor("Failure Recency", "Settlements", clamp(fails30 * 2.0 + (fails90 - fails30) * 0.5), 10,
                        String.format("%d fails in last 30d, %d in the prior 60d.", fails30, fails90 - fails30)));
                sf.add(factor("Root-Cause Concentration", "Penalties", clamp(dominant30 * 3.0), 12,
                        dominant == null ? "No recurring root cause." : String.format("%d recurring %s fails in 30d.", dominant30, dominant.name())));
                sf.add(factor("Financial Exposure", "Claims", clamp((receivable + payable) / 2300.0), 12,
                        String.format("$%,.0f gross open-claim exposure.", receivable + payable)));
                sf.add(factor("Cost Impact", "Penalties", clamp(cost90 / 4000.0), 12,
                        String.format("$%,.0f in settlement penalties over 90d.", cost90)));
                sf.add(factor("Claim Imbalance", "Claims", claimImbalanceScore(receivable, payable), 8,
                        String.format("Receivable $%,.0f vs payable $%,.0f.", receivable, payable)));
                sf.add(factor("KYC / Sanctions", "KYC", kycScore(kyc), 10, kycRationale(kyc)));
                sf.add(factor("Trend Momentum", "Trades", trendScore(trend), 8,
                        "Settlement trend is " + trend + "."));
                sf.add(factor("Payment Timeliness", "Payments", clamp(3 + paymentIssues * 1.5), 8,
                        String.format("%d funding/confirmation delays in 90d.", paymentIssues)));
                sf.add(factor("News Sentiment", "News", newsScore(news90, newsPos, newsNeg), 5,
                        String.format("%d negative vs %d positive news items (90d).", newsNeg, newsPos)));

                double settlementRaw = sf.stream().mapToDouble(RiskFactor::getWeightedPoints).sum();
                int settlementScore = round1to10(settlementRaw);
                RiskTier tier = tierOf(settlementScore);

                // ---- 10 relationship-health factors (higher = healthier) ---------
                List<RiskFactor> rf = buildRelationshipFactors(cp, notes, claims, fails30, news);
                double relationshipRaw = rf.stream().mapToDouble(RiskFactor::getWeightedPoints).sum();
                int relationshipScore = round1to10(relationshipRaw);

                // ---- urgent flags -------------------------------------------------
                List<String> flags = new ArrayList<>();
                if (dominant != null && dominant30 >= 3) {
                    flags.add(String.format("%d %s fails in the last 30 days", dominant30, dominant.name()));
                }
                if (kyc != null && kyc.getState() == KycState.REVIEW_DUE) {
                    flags.add("KYC review due on " + kyc.getNextReviewDue());
                }
                if (netBalance < 0) {
                    flags.add(String.format("Net payable of $%,.0f outstanding", Math.abs(netBalance)));
                }
                if (trend == Trend.WORSENING) {
                    flags.add("Settlement risk trend is WORSENING");
                }
                if (cost90 >= 20_000) {
                    flags.add(String.format("$%,.0f in settlement penalties over 90 days", cost90));
                }

                return RiskScore.builder()
                        .counterpartyId(counterpartyId)
                        .settlementRiskScore(settlementScore)
                        .riskTier(tier)
                        .relationshipHealthScore(relationshipScore)
                        .primaryRootCause(dominant == null ? "NONE" : dominant.name())
                        .totalCost90d(cost90)
                        .netBalance(netBalance)
                        .netBalanceDirection(netBalance > 0 ? "THEY_OWE_US"
                                : netBalance < 0 ? "WE_OWE_COUNTERPARTY" : "SETTLED")
                        // Credit-risk exposure only exists when the counterparty owes us.
                        .creditRiskExposure(Math.max(netBalance, 0))
                        .trend(trend)
                        .urgentFlags(flags)
                        .settlementFactors(sf)
                        .relationshipFactors(rf)
                        .build();
            }

    private List<RiskFactor> buildRelationshipFactors(Counterparty cp, List<CrmNote> notes,
                                                      List<Claim> claims, long fails30, List<MarketNews> news) {
        double years = ChronoUnit.DAYS.between(cp.getOnboardedDate(), AS_OF) / 365.0;

        long notesRecent = notes.stream().filter(n -> within(n.getTimestamp().toLocalDate(), 30)).count();
        long negRecent = notes.stream().filter(n -> within(n.getTimestamp().toLocalDate(), 30))
                .filter(n -> n.getSentiment() == NewsSentiment.NEGATIVE).count();
        long posRecent = notes.stream().filter(n -> within(n.getTimestamp().toLocalDate(), 30))
                .filter(n -> n.getSentiment() == NewsSentiment.POSITIVE).count();

        long openClaims = claims.stream().filter(c -> within(c.getRaisedDate(), 120)).count();
        long notes90 = notes.stream().filter(n -> within(n.getTimestamp().toLocalDate(), 90)).count();
        boolean crossSell = news.stream().anyMatch(MarketNews::isCrossSellSignal);

        List<RiskFactor> rf = new ArrayList<>();
        rf.add(factor("Revenue Contribution", "CRM", clamp(cp.getAnnualRevenueToBank() / 500_000.0), 20,
                String.format("$%,.0f annual revenue to the bank.", cp.getAnnualRevenueToBank())));
        rf.add(factor("Tenure & Loyalty", "KYC", clamp(years * 0.7), 15,
                String.format("%.1f-year relationship.", years)));
        rf.add(factor("Recent Sentiment", "CRM", sentimentScore(notesRecent, posRecent, negRecent), 20,
                String.format("%d negative vs %d positive notes in last 30d.", negRecent, posRecent)));
        rf.add(factor("Claim / Complaint Friction", "Claims", clamp(10 - (openClaims * 1.5 + fails30 * 1.5)), 15,
                String.format("%d open claims, %d fails in 30d.", openClaims, fails30)));
        rf.add(factor("Engagement", "CRM", clamp(notes90 * 1.5), 15,
                String.format("%d touchpoints logged in 90d.", notes90)));
        rf.add(factor("Cross-Sell / Growth", "News", crossSell ? 8.0 : 4.0, 15,
                crossSell ? "Active growth / cross-sell signal detected." : "No active growth signal."));
        return rf;
    }

    // ---- scoring helpers --------------------------------------------------

    private RiskFactor factor(String name, String source, double score, int weight, String rationale) {
        double s = Math.round(score * 100.0) / 100.0;
        return RiskFactor.builder().name(name).source(source).score(s).weightPct(weight)
                .weightedPoints(Math.round(s * weight) / 100.0).rationale(rationale).build();
    }

    private double claimImbalanceScore(double receivable, double payable) {
        double total = receivable + payable;
        if (total <= 0) return 3.0;
        return clamp(5 + 5 * (payable - receivable) / total);
    }

    private double kycScore(KycStatus kyc) {
        if (kyc == null) return 5.0;
        if (kyc.isSanctionsHit()) return 10.0;
        return switch (kyc.getState()) {
            case EXPIRED -> 9.0;
            case REVIEW_DUE -> 6.0;
            case PENDING -> 7.0;
            case VERIFIED -> 2.0;
        };
    }

    private String kycRationale(KycStatus kyc) {
        if (kyc == null) return "No KYC record.";
        if (kyc.isSanctionsHit()) return "Sanctions/watchlist hit flagged.";
        return "KYC state " + kyc.getState() + ", next review " + kyc.getNextReviewDue() + ".";
    }

    private double trendScore(Trend t) {
        return switch (t) {
            case WORSENING -> 8.0;
            case STABLE -> 4.0;
            case IMPROVING -> 2.0;
        };
    }

    private double newsScore(long total, long pos, long neg) {
        if (total == 0) return 5.0;
        return clamp(5 + 5.0 * (neg - pos) / (neg + pos + 1));
    }

    private double sentimentScore(long total, long pos, long neg) {
        if (total == 0) return 5.0;
        return clamp(5 + 5.0 * (pos - neg) / (pos + neg));
    }

    private RiskTier tierOf(int score) {
        if (score <= 3) return RiskTier.LOW;
        if (score <= 5) return RiskTier.MEDIUM;
        if (score <= 7) return RiskTier.HIGH;
        return RiskTier.CRITICAL;
    }

    private int round1to10(double raw) {
        long r = Math.round(raw);
        return (int) Math.max(1, Math.min(10, r));
    }

    private double clamp(double v) { return Math.max(0, Math.min(10, v)); }

    private boolean within(LocalDate date, int days) {
        long d = daysAgo(date);
        return d >= 0 && d <= days;
    }

    private long daysAgo(LocalDate date) { return ChronoUnit.DAYS.between(date, AS_OF); }

    /** Convenience for ranking: risk scores for all counterparties, highest first. */
    public List<RiskScore> allScoresRanked() {
        return store.allCounterparties().stream()
                .map(cp -> score(cp.getId()))
                .sorted(Comparator.comparingInt(RiskScore::getSettlementRiskScore).reversed()
                      .thenComparing(rs -> -rs.getTotalCost90d()))
                .collect(Collectors.toList());
    }
}
