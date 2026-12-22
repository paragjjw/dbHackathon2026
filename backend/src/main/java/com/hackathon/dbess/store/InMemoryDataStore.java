package com.hackathon.dbess.store;

import com.hackathon.dbess.model.Claim;
import com.hackathon.dbess.model.Counterparty;
import com.hackathon.dbess.model.CrmNote;
import com.hackathon.dbess.model.FxHedge;
import com.hackathon.dbess.model.Investment;
import com.hackathon.dbess.model.KycStatus;
import com.hackathon.dbess.model.MarketNews;
import com.hackathon.dbess.model.Meeting;
import com.hackathon.dbess.model.MeetingOutcome;
import com.hackathon.dbess.model.SettlementFail;
import com.hackathon.dbess.model.Trade;
import com.hackathon.dbess.model.User;
import com.hackathon.dbess.model.enums.ClaimDirection;
import com.hackathon.dbess.model.enums.ClaimStatus;
import com.hackathon.dbess.model.enums.CounterpartyType;
import com.hackathon.dbess.model.enums.FailReason;
import com.hackathon.dbess.model.enums.KycState;
import com.hackathon.dbess.model.enums.MeetingStatus;
import com.hackathon.dbess.model.enums.NewsSentiment;
import com.hackathon.dbess.model.enums.ResolutionStatus;
import com.hackathon.dbess.model.enums.TradeStatus;
import com.hackathon.dbess.model.enums.UserRole;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import static java.util.Collections.list;

/**
 * Single source of truth for the demo. Everything lives in thread-safe in-memory
 * collections. No database is used. Restarting the app reseeds the demo.
 */
@Component
public class InMemoryDataStore {

    /** Fixed "today" so the seeded demo numbers are stable and reproducible. */
    public static final LocalDate AS_OF = LocalDate.of(2026, 7, 23);

    public static final String MERIDIAN_ID = "MER-4471";

    private final Map<String, Counterparty> counterparties = new ConcurrentHashMap<>();
    private final Map<String, List<Trade>> tradesByCp = new ConcurrentHashMap<>();
    private final Map<String, List<SettlementFail>> failsByCp = new ConcurrentHashMap<>();
    private final Map<String, List<Claim>> claimsByCp = new ConcurrentHashMap<>();
    private final Map<String, List<CrmNote>> notesByCp = new ConcurrentHashMap<>();
    private final Map<String, KycStatus> kycByCp = new ConcurrentHashMap<>();
    private final Map<String, List<FxHedge>> hedgesByCp = new ConcurrentHashMap<>();
    private final Map<String, List<MarketNews>> newsByCp = new ConcurrentHashMap<>();
    private final Map<String, List<MeetingOutcome>> outcomesByCp = new ConcurrentHashMap<>();
    private final Map<String, List<Investment>> investmentsByCp = new ConcurrentHashMap<>();
    private final List<Meeting> meetings = new CopyOnWriteArrayList<>();
    private final List<User> users = new CopyOnWriteArrayList<>();

    private final AtomicInteger idSeq = new AtomicInteger(1000);

    // ------------------------------------------------------------------ seeding

    @PostConstruct
    public void seed() {
        seedUsers();
        seedMeridian();
        seedOtherCounterparties();
        seedInvestmentsAndMeetings();
    }

    private void seedUsers() {
        users.add(User.builder().userId("ops-01").fullName("Priya Nair")
                .role(UserRole.OPS).email("priya.nair@db.com").build());
        users.add(User.builder().userId("rm-01").fullName("James Whitfield")
                .role(UserRole.RM).email("james.whitfield@db.com").build());
    }

    /** Meridian Capital Partners — reproduces the spec numbers exactly. */
    private void seedMeridian() {
        String id = MERIDIAN_ID;
        counterparties.put(id, Counterparty.builder()
                .id(id)
                .legalName("Meridian Capital Partners")
                .shortName("Meridian")
                .lei("549300MERIDIAN4471XZ")
                .type(CounterpartyType.HEDGE_FUND)
                .domicile("United Kingdom")
                .relationshipManager("James Whitfield")
                .opsOwner("Priya Nair")
                .onboardedDate(LocalDate.of(2016, 3, 14))
                .aum(4_200_000_000d)
                .annualRevenueToBank(3_100_000d)
                .products(new ArrayList<>(List.of("Prime Brokerage", "FX", "Custody", "Securities Lending")))
                .resolutionStatus(ResolutionStatus.NONE)
                .build());

        // --- Settlement fails: penalties sum to exactly 29,700 ---
        List<SettlementFail> fails = list(failsByCp, id);
        fails.add(fail(id, "T-MER-0181", d(2026, 7, 18), FailReason.SSI_MISMATCH, 12_000_000, 8_500));
        fails.add(fail(id, "T-MER-0176", d(2026, 7, 5), FailReason.SSI_MISMATCH, 9_500_000, 7_200));
        fails.add(fail(id, "T-MER-0169", d(2026, 6, 28), FailReason.SSI_MISMATCH, 7_000_000, 6_000));
        fails.add(fail(id, "T-MER-0142", d(2026, 5, 20), FailReason.LATE_CONFIRMATION, 5_000_000, 4_000));
        fails.add(fail(id, "T-MER-0128", d(2026, 5, 2), FailReason.INSUFFICIENT_FUNDS, 6_000_000, 4_000));

        // Matching FAILED trades + a batch of SETTLED trades so the fail-rate is realistic.
        List<Trade> trades = list(tradesByCp, id);
        for (SettlementFail f : fails) {
            trades.add(Trade.builder().tradeId(f.getTradeId()).counterpartyId(id)
                    .tradeDate(f.getFailDate().minusDays(2)).valueDate(f.getFailDate())
                    .instrument("US10Y").currency("USD").notional(f.getNotional()).status(TradeStatus.FAILED).failReason(f.getReason()).build());
        }
        String[] instr = {"AAPL", "MSFT", "US10Y", "BUND", "EUR/USD", "GBP/USD", "GOOGL", "JPM"};
        for (int i = 0; i < 12; i++) {
            LocalDate td = AS_OF.minusDays(6 + i * 6);
            trades.add(Trade.builder().tradeId("T-MER-S" + i).counterpartyId(id)
                    .tradeDate(td).valueDate(td.plusDays(2))
                    .instrument(instr[i % instr.length]).currency("USD")
                    .notional(2_000_000 + i * 350_000d).status(TradeStatus.SETTLED).build());
        }

        // --- Claims: net balance = 3,000 - 8,500 = -5,500 (we owe them) ---
        List<Claim> claims = list(claimsByCp, id);
        claims.add(Claim.builder().claimId("CLM-MER-01").counterpartyId(id)
                .raisedDate(d(2026, 6, 30)).direction(ClaimDirection.RECEIVABLE).amount(3_000)
                .status(ClaimStatus.OPEN).description("Interest claim on late-settled US10Y trade").build());
        claims.add(Claim.builder().claimId("CLM-MER-02").counterpartyId(id)
                .raisedDate(d(2026, 7, 8)).direction(ClaimDirection.PAYABLE).amount(8_500)
                .status(ClaimStatus.OPEN).description("Counterparty compensation for SSI-mismatch fail").build());

        // --- CRM notes (recent sentiment skews negative because of the fails) ---
        List<CrmNote> notes = list(notesByCp, id);
        notes.add(note(id, ldt(2026, 7, 19, 9, 15), "Priya Nair",
                "Third SSI mismatch this month — ops escalated to counterparty back office.", NewsSentiment.NEGATIVE));
        notes.add(note(id, ldt(2026, 7, 10, 16, 40), "James Whitfield",
                "Client frustrated by repeated fails; wants a single point of contact.", NewsSentiment.NEGATIVE));
        notes.add(note(id, ldt(2026, 6, 22, 11, 0), "James Whitfield",
                "Meridian exploring a USD 200M capital raise — potential prime brokerage upsell.", NewsSentiment.POSITIVE));
        notes.add(note(id, ldt(2026, 5, 30, 14, 20), "James Whitfield",
                "Strong FX flow this quarter;Frelationship strategically important.", NewsSentiment.POSITIVE));

                // --- KYC: review due in ~6 days ---
                kycByCp.put(id, KycStatus.builder().counterpartyId(id).state(KycState.REVIEW_DUE)
                        .lastReviewed(d(2025, 7, 29)).nextReviewDue(d(2026, 7, 29)).sanctionsHit(false).build());

        // --- FX hedges with varied expiries ---
        List<FxHedge> hedges = list(hedgesByCp, id);
        hedges.add(FxHedge.builder().hedgeId("FX-MER-01").counterpartyId(id).currencyPair("EUR/USD")
                .notional(50_000_000).expiry(d(2026, 8, 15)).markToMarket(-420_000).build());
        hedges.add(FxHedge.builder().hedgeId("FX-MER-02").counterpartyId(id).currencyPair("GBP/USD")
                        .notional(30_000_000).expiry(d(2026, 9, 30)).markToMarket(180_000).build());

        // --- Market news incl. the cross-sell signal ---
        List<MarketNews> news = list(newsByCp, id);
        news.add(MarketNews.builder().newsId("NWS-MER-01").counterpartyId(id).date(d(2026, 7, 15))
                .headline("Meridian Capital plans USD 200M fund raise to expand credit strategy")
                .sentiment(NewsSentiment.POSITIVE).crossSellSignal(true).build());
        news.add(MarketNews.builder().newsId("NWS-MER-02").counterpartyId(id).date(d(2026, 6, 20))
                .headline("Meridian reshuffles back-office operations team")
                .sentiment(NewsSentiment.NEGATIVE).crossSellSignal(false).build());
    }

    /** ~29 additional counterparties so the Top-10 watchlist is meaningful. */
    private void seedOtherCounterparties() {
        String[] names = {
                "Northwind Asset Management", "Blackstone Ridge Capital", "Aurora Pension Trust",
                "Silverline Securities", "Kepler Global Advisors", "Ironbridge Hedge Fund",
                "Cobalt Bank AG", "Meridian Arc Insurance", "Halcyon Investors", "Vantage Point Capital",
                "Pinnacle Wealth Partners", "Redwood Macro Fund", "Solstice Asset Management",
                "Brightwater Bank", "Cardinal Capital Group", "Everest Pension Fund",
                "Lighthouse Securities", "Onyx Global Markets", "Sequoia Prime Partners",
                "Tributary Capital", "Union Crest Bank", "Vega Quant Fund", "Whitmore Advisors",
                "Zephyr Asset Management", "Ardent Credit Partners", "Beacon Hill Capital",
                "Crestpoint Insurance", "Dunmore Hedge Fund", "Ellington Reserve Bank"
        };
        CounterpartyType[] types = CounterpartyType.values();
        String[] rms = {"James Whitfield", "Sofia Marchetti", "David Osei", "Lena Fischer"};
        FailReason[] reasons = FailReason.values();
        Random rnd = new Random(4471); // deterministic

        for (int i = 0; i < names.length; i++) {
            String code = names[i].substring(0, 3).toUpperCase() + "-" + (2100 + i * 37 % 8000);
            CounterpartyType type = types[i % types.length];
            counterparties.put(code, Counterparty.builder()
                    .id(code).legalName(names[i]).shortName(names[i].split(" ")[0])
                    .lei(i % 3 == 0 ? null : String.format("5493%05dGLOBAL00XZ", i))  // ~1/3 missing LEI
                    .type(type).domicile(i == 7 ? "" : domicile(i))                     // one blank domicile
                    .relationshipManager(rms[i % rms.length]).opsOwner("Priya Nair")
                    .onboardedDate(d(2014 + i % 10, 1 + i % 12, 1 + i % 27))
                    .aum(500_000_000d + rnd.nextInt(6000) * 1_000_000d)
                    .annualRevenueToBank(200_000d + rnd.nextInt(4000) * 1_000d)
                    .products(new ArrayList<>(List.of("FX", "Custody")))
                    .resolutionStatus(ResolutionStatus.NONE).build());

            List<Trade> trades = list(tradesByCp, code);
            List<SettlementFail> fails = list(failsByCp, code);
            int settled = 4 + rnd.nextInt(8);
            for (int t = 0; t < settled; t++) {
                LocalDate td = AS_OF.minusDays(1 + rnd.nextInt(89));
                trades.add(Trade.builder().tradeId(code + "-S" + t).counterpartyId(code)
                        .tradeDate(td).valueDate(td.plusDays(2)).instrument("US10Y").currency("USD")
                                        .notional(1_000_000d + rnd.nextInt(20) * 500_000d)
                                        .status(TradeStatus.SETTLED).build());
            }
            int nFails = rnd.nextInt(6); // 0-5 fails
            for (int f = 0; f < nFails; f++) {
                LocalDate fd = AS_OF.minusDays(1 + rnd.nextInt(85));
                FailReason r = reasons[rnd.nextInt(reasons.length)];
                double notional = 2_000_000d + rnd.nextInt(20) * 500_000d;
                fails.add(fail(code, code + "-F" + f, fd, r, notional, 1_500 + rnd.nextInt(60) * 100));
                trades.add(Trade.builder().tradeId(code + "-F" + f).counterpartyId(code)
                                 .tradeDate(fd.minusDays(2)).valueDate(fd).instrument("US10Y").currency("USD")
                        .notional(notional).status(TradeStatus.FAILED).failReason(r).build());
            }

            List<Claim> claims = list(claimsByCp, code);
            if (rnd.nextBoolean()) {
                claims.add(Claim.builder().claimId(code + "-C1").counterpartyId(code)
                        .raisedDate(AS_OF.minusDays(rnd.nextInt(60)))
                        .direction(rnd.nextBoolean() ? ClaimDirection.RECEIVABLE : ClaimDirection.PAYABLE)
                        .amount(1_000d + rnd.nextInt(40) * 500d).status(ClaimStatus.OPEN)
                        .description("Settlement interest claim").build());
            }

            List<CrmNote> notes = list(notesByCp, code);
            notes.add(note(code, ldt(2026, 6, 1 + i % 27, 10, 0), rms[i % rms.length],
                    "Quarterly review completed; relationship stable.",
                    i % 3 == 0 ? NewsSentiment.NEGATIVE : NewsSentiment.POSITIVE));
            if (i == 3) {
                // seeded duplicate CRM note (same author/text/timestamp) -> data-quality finding
                notes.add(note(code, ldt(2026, 6, 1 + i % 27, 10, 0), rms[i % rms.length],
                        "Quarterly review completed; relationship stable.", NewsSentiment.POSITIVE));
            }
            if (i == 5) {// seeded incomplete/invalid trade (blank currency) -> data-quality finding
                        trades.add(Trade.builder().tradeId(code + "-INC").counterpartyId(code)
                                .tradeDate(AS_OF.minusDays(9)).valueDate(AS_OF.minusDays(7))
                                .instrument("US10Y").currency("").notional(0d)
                                .status(TradeStatus.SETTLED).build());
            }

            kycByCp.put(code, KycStatus.builder().counterpartyId(code)
                    .state(i % 5 == 0 ? KycState.REVIEW_DUE : KycState.VERIFIED)
                    .lastReviewed(AS_OF.minusMonths(6 + i % 6))
                    .nextReviewDue(AS_OF.plusMonths(1 + i % 6)).sanctionsHit(false).build());

            List<FxHedge> hedges = list(hedgesByCp, code);
            hedges.add(FxHedge.builder().hedgeId(code + "-H1").counterpartyId(code).currencyPair("EUR/USD")
                    .notional(10_000_000d + rnd.nextInt(50) * 1_000_000d)
                    .expiry(AS_OF.plusDays(10 + rnd.nextInt(120)))
                    .markToMarket((rnd.nextInt(1000) - 500) * 1_000d).build());

            List<MarketNews> news = list(newsByCp, code);
            boolean cross = i % 4 == 0;
            news.add(MarketNews.builder().newsId(code + "-N1").counterpartyId(code)
                    .date(AS_OF.minusDays(rnd.nextInt(40)))
                    .headline(cross ? names[i]
                            + " announces expansion into private credit"
                            : names[i] + " reports steady quarterly performance")
                    .sentiment(cross ? NewsSentiment.POSITIVE : NewsSentiment.NEUTRAL)
                    .crossSellSignal(cross).build());
        }
    }

    /**
     * Seeds a broad set of investments/holdings (beyond FX hedges) for every
     * counterparty, plus a realistic mix of past and upcoming RM meetings.
     */
    private void seedInvestmentsAndMeetings() {
        Random rnd = new Random(9931);
        String[][] catalog = {
                {"Prime Brokerage Financing", "Financing"},
                {"Securities Lending", "Securities Lending"},
                {"US Treasury Bond Portfolio", "Fixed Income"},
                {"Corporate Bond Holdings", "Fixed Income"},
                {"Equity Custody Portfolio", "Equity"},
                {"Structured Note", "Structured"},
                {"Repo Financing", "Financing"},
        };
        for (Counterparty cp : counterparties.values()) {
            List<Investment> inv = list(investmentsByCp, cp.getId());
            int n = 3 + rnd.nextInt(3); // 3-5 positions
            for (int k = 0; k < n; k++) {
                String[] c = catalog[(k + Math.abs(cp.getId().hashCode())) % catalog.length];
                double notional = 5_000_000d + rnd.nextInt(120) * 1_000_000d;
                double pnl = (rnd.nextInt(2000) - 900) * 1_000d;
                inv.add(Investment.builder()
                        .investmentId(cp.getId() + "-INV-" + k)
                        .counterpartyId(cp.getId())
                        .product(c[0]).category(c[1]).currency("USD")
                        .notional(notional).marketValue(notional + pnl).unrealizedPnl(pnl)
                        .build());
            }
        }

        // Meridian: explicit, meaningful meetings (past + upcoming).
        Counterparty mer = counterparties.get(MERIDIAN_ID);
        meetings.add(meeting(mer, "Quarterly settlement review", ldt(2026, 7, 2, 10, 0), MeetingStatus.PAST, true,
                "Reviewed recurring SSI mismatches; agreed remediation plan with back office."));
        meetings.add(meeting(mer, "Prime brokerage upsell discussion", ldt(2026, 6, 12, 15, 30), MeetingStatus.PAST, true,
                "Explored financing to support the USD 200M raise."));
        meetings.add(meeting(mer, "Relationship review & remediation follow-up", ldt(2026, 7, 30, 10, 0), MeetingStatus.UPCOMING, false, null));
        meetings.add(meeting(mer, "KYC refresh checkpoint", ldt(2026, 8, 6, 14, 0), MeetingStatus.UPCOMING, false, null));

        // A mix of past/upcoming meetings for other counterparties, per their RM.
        Random mr = new Random(555);
        for (Counterparty cp : new ArrayList<>(counterparties.values())) {
            if (cp.getId().equals(MERIDIAN_ID)) continue;
            if (mr.nextInt(100) < 60) {
                meetings.add(meeting(cp, "Quarterly relationship review",
                        ldt(2026, 6, 1 + mr.nextInt(27), 9 + mr.nextInt(7), 0), MeetingStatus.PAST,
                        mr.nextBoolean(), mr.nextBoolean() ? "Relationship stable; no escalations." : null));
            }
            if (mr.nextInt(100) < 50) {
                meetings.add(meeting(cp, "Portfolio & exposure catch-up",
                        ldt(2026, 8, 1 + mr.nextInt(27), 9 + mr.nextInt(7), 0), MeetingStatus.UPCOMING, false, null));
            }
        }
    }

    private Meeting meeting(Counterparty cp, String title, LocalDateTime at, MeetingStatus status,
                                  boolean logged, String outcome) {
        return Meeting.builder()
                .meetingId("MTG-" + idSeq.incrementAndGet())
                .counterpartyId(cp.getId())
                .counterpartyName(cp.getLegalName())
                .rmName(cp.getRelationshipManager())
                .title(title).scheduledAt(at).status(status)
                .outcomeLogged(logged).outcomeSummary(outcome).build();
    }

    // ------------------------------------------------------------------ helpers

    private String domicile(int i) {
        String[] d = {"United States", "United Kingdom", "Germany", "Singapore", "Switzerland", "Japan", "France"};
        return d[i % d.length];
    }

        private SettlementFail fail(String cp, String tradeId, LocalDate date, FailReason r, double notional, double penalty) {
            return SettlementFail.builder().failId("F-" + idSeq.incrementAndGet()).counterpartyId(cp)
                    .tradeId(tradeId).failDate(date).reason(r).notional(notional)
                    .penaltyCost(penalty).resolved(false).build();
        }

        private CrmNote note(String cp, LocalDateTime ts, String author, String text, NewsSentiment s) {
            return CrmNote.builder().noteId("N-" + idSeq.incrementAndGet()).counterpartyId(cp)
                    .timestamp(ts).author(author).text(text).sentiment(s).build();
        }

    private static LocalDate d(int y, int m, int day) { return LocalDate.of(y, m, day); }

    private static LocalDateTime ldt(int y, int m, int day, int h, int min) {
        return LocalDateTime.of(y, m, day, h, min);
    }

    private <T> List<T> list(Map<String, List<T>> map, String key) {
        return map.computeIfAbsent(key, k -> new CopyOnWriteArrayList<>());
    }

    // ------------------------------------------------------------------ accessors

    public List<Counterparty> allCounterparties() { return new ArrayList<>(counterparties.values()); }

    public Counterparty counterparty(String id) { return counterparties.get(id); }

    public boolean exists(String id) { return counterparties.containsKey(id); }

    public List<Trade> trades(String id) { return tradesByCp.getOrDefault(id, List.of()); }

    public List<SettlementFail> fails(String id) { return failsByCp.getOrDefault(id, List.of()); }

    public List<Claim> claims(String id) { return claimsByCp.getOrDefault(id, List.of()); }

    public List<CrmNote> notes(String id) { return notesByCp.getOrDefault(id, List.of()); }

    public KycStatus kyc(String id) { return kycByCp.get(id); }

    public List<FxHedge> hedges(String id) { return hedgesByCp.getOrDefault(id, List.of()); }

    public List<MarketNews> news(String id) { return newsByCp.getOrDefault(id, List.of()); }

    public List<MeetingOutcome> outcomes(String id) { return outcomesByCp.getOrDefault(id, List.of()); }

    public List<Investment> investments(String id) { return investmentsByCp.getOrDefault(id, List.of()); }

    public List<Meeting> allMeetings() { return new ArrayList<>(meetings); }

    public List<Meeting> meetingsByRm(String rm) {
        return meetings.stream().filter(m -> m.getRmName().equalsIgnoreCase(rm)).collect(Collectors.toList());
    }

    public Meeting meeting(String meetingId) {
        return meetings.stream().filter(m -> m.getMeetingId().equals(meetingId)).findFirst().orElse(null);
    }

    public List<Counterparty> counterpartiesByRm(String rm) {
        return counterparties.values().stream()
                .filter(c -> c.getRelationshipManager() != null && c.getRelationshipManager().equalsIgnoreCase(rm))
                .collect(Collectors.toList());
    }

    public List<String> relationshipManagers() {
        return counterparties.values().stream()
                .map(Counterparty::getRelationshipManager)
                .filter(java.util.Objects::nonNull)
                .distinct().sorted().collect(Collectors.toList());
    }

    public List<User> users() { return new ArrayList<>(users); }

    // ------------------------------------------------------------------ mutators (feedback loop)

    public void addSettlementFail(SettlementFail f) {
        list(failsByCp, f.getCounterpartyId()).add(f);
        list(tradesByCp, f.getCounterpartyId()).add(Trade.builder()
                .tradeId(f.getTradeId()).counterpartyId(f.getCounterpartyId())
                .tradeDate(f.getFailDate().minusDays(2)).valueDate(f.getFailDate())
                .instrument("US10Y").currency("USD").notional(f.getNotional())
                .status(TradeStatus.FAILED).failReason(f.getReason()).build());
    }

    public void addCrmNote(CrmNote n) { list(notesByCp, n.getCounterpartyId()).add(n); }

    public void addMeetingOutcome(MeetingOutcome o) { list(outcomesByCp, o.getCounterpartyId()).add(o); }

    public void addMeeting(Meeting m) { meetings.add(m); }

    public void markMeetingLogged(String meetingId, String outcomeSummary) {
        Meeting m = meeting(meetingId);
        if (m != null) {
            m.setOutcomeLogged(true);
            m.setOutcomeSummary(outcomeSummary);
        }
    }

    public void setResolutionStatus(String id, ResolutionStatus status) {
        Counterparty cp = counterparties.get(id);
        if (cp != null) { cp.setResolutionStatus(status); }
    }

    public String nextId(String prefix) { return prefix + "-" + idSeq.incrementAndGet(); }
}
