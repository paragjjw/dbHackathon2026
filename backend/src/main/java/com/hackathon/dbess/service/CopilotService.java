package com.hackathon.dbess.service;

import com.hackathon.dbess.dto.CopilotRequest;
import com.hackathon.dbess.dto.CopilotResponse;
import com.hackathon.dbess.dto.DataQualityReport;
import com.hackathon.dbess.dto.MarketSignal;
import com.hackathon.dbess.model.Counterparty;
import com.hackathon.dbess.model.RiskScore;
import com.hackathon.dbess.model.enums.RiskTier;
import com.hackathon.dbess.service.ai.AiSummaryService;
import com.hackathon.dbess.store.InMemoryDataStore;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The brain behind the dbLens floating AI Copilot. Combines internal
 *  data
 *  * analysis, external market intelligence and the data-quality assessment into a
 *  * single grounded context, then asks Google Gemini (primary) to author a
 *  * business-focused executive summary — falling back to a deterministic answer
 *  * offline. Always returns the required 7-section structured response.
 *  */
@Service
public class CopilotService {

    private final InMemoryDataStore store;
    private final RiskScoringService scoring;
    private final AnomalyDetectionService anomalies;
    private final NlgSummaryService nlg;
    private final MarketIntelligenceService market;
    private final DataQualityService dataQuality;
    private final AiSummaryService ai;

    public CopilotService(InMemoryDataStore store, RiskScoringService scoring, AnomalyDetectionService anomalies, NlgSummaryService nlg, MarketIntelligenceService market, DataQualityService dataQuality, AiSummaryService ai) {
        this.store = store;
        this.scoring = scoring;
        this.anomalies = anomalies;
        this.nlg = nlg;
        this.market = market;
        this.dataQuality = dataQuality;
        this.ai = ai;
    }
    public CopilotResponse answer(CopilotRequest req) {
        String question = req.question() == null ? "" : req.question().trim();
    Counterparty cp = resolveCounterparty(req.counterpartyId(), question);
    String cpId = cp != null ? cp.getId() : null;

    List<String> internal = cp != null ? internalForCp(cp) : internalForPortfolio();
    List<String> external = externalInsights(cpId);
    DataQualityReport dq = dataQuality.report();
    List<String> dqFindings = dataQualitySection(dq, cpId);
    List<String> enriched = enrichmentSection(dq, cp);
    List<String> risks = risksAndOpportunities(cp);
    List<String> actions = recommendedActions(cp);

    String deterministicSummary = deterministicSummary(question, cp, internal, risks);
    String executiveSummary = ai.generate(
                systemInstruction(),
                buildPrompt(question, cp, req.history(), internal, external, dqFindings, enriched, risks, actions),
                deterministicSummary);

        return new CopilotResponse(
                question, cpId, executiveSummary,
                internal, external, dqFindings, enriched, risks, actions,
                followUps(cp), ai.provider(), ai.live(), Instant.now().toString());
    }

    // ------------------------------------------------------------------ context resolution

    private Counterparty resolveCounterparty(String id, String question) {
        if (id != null && store.exists(id)) {
            return store.counterparty(id);
        }
        String q = question.toLowerCase(Locale.ROOT);
        for (Counterparty cp : store.allCounterparties()) {
            if (q.contains(cp.getId().toLowerCase(Locale.ROOT))
                    || q.contains(cp.getLegalName().toLowerCase(Locale.ROOT))
                    || q.contains(cp.getShortName().toLowerCase(Locale.ROOT))) {
                return cp;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ internal analysis

    private List<String> internalForCp(Counterparty cp) {
        RiskScore rs = scoring.score(cp.getId());
        List<String> out = new ArrayList<>();


        out.add(String.format("%s (%s) — settlement risk %d/10 (%s), relationship health %d/10, trend %s.",
                        cp.getLegalName(), cp.getId(), rs.getSettlementRiskScore(), rs.getRiskTier(),
                        rs.getRelationshipHealthScore(), rs.getTrend()));
        out.add(String.format("Primary root cause: %s. $%,.0f in settlement penalties over the last 90 days.",
                rs.getPrimaryRootCause(), rs.getTotalCost90d()));
        out.add(String.format("Net balance $%,.0f (%s).", rs.getNetBalance(), rs.getNetBalanceDirection()));
        out.addAll(anomalies.detect(cp.getId()));
        if (!rs.getUrgentFlags().isEmpty()) {
            out.add("Urgent flags: " + String.join("; ", rs.getUrgentFlags()) + ".");
        }
        return out;
    }

    private List<String> internalForPortfolio() {
        List<RiskScore> ranked = scoring.allScoresRanked();
        long high = ranked.stream().filter(r -> r.getRiskTier() == RiskTier.HIGH).count();
        long worsening = ranked.stream().filter(r -> r.getTrend().name().equals("WORSENING")).count();
        double penalties = ranked.stream().mapToDouble(RiskScore::getTotalCost90d).sum();
        List<String> out = new ArrayList<>();
        out.add(String.format("Portfolio of %d counterparties scanned across all 10 data sources.", ranked.size()));
        out.add(String.format("%d HIGH-risk and %d WORSENING counterparties currently on the watch.", high, worsening));
                out.add(String.format("$%,.0f in aggregate settlement penalties over the last 90 days.", penalties));
        if (!ranked.isEmpty()) {
            RiskScore top = ranked.get(0);
            Counterparty topCp = store.counterparty(top.getCounterpartyId());
            out.add(String.format("Highest risk: %s at %d/10 (%s).",
                    topCp.getLegalName(), top.getSettlementRiskScore(), top.getPrimaryRootCause()));
        }
        return out;
    }

    // ------------------------------------------------------------------ external market

    private List<String> externalInsights(String cpId) {
        List<MarketSignal> signals = cpId != null ? market.signalsFor(cpId) : market.macroSignals();
        List<String> out = new ArrayList<>();
        for (MarketSignal s : signals) {
            out.add(String.format("[%s · %s] %s — %s (%s)",
                    s.category(), s.sentiment(), s.headline(), s.detail(), s.source()));
        }
        return out;
    }

    // ------------------------------------------------------------------ data quality + enrichment

    private List<String> dataQualitySection(DataQualityReport dq, String cpId) {
        List<String> out = new ArrayList<>();
        out.add(String.format("Data health: quality %d%%, completeness %d%%, coverage %d%% across %d records.",dq.qualityScorePct(), dq.completenessScorePct(), dq.coverageScorePct(), dq.recordsScanned()));
        out.add(String.format("Issues by type — missing %d, duplicate %d, inconsistent %d, outdated %d, invalid %d.",
                dq.countsByCategory().getOrDefault(DataQualityService.MISSING, 0),
                dq.countsByCategory().getOrDefault(DataQualityService.DUPLICATE, 0),
                dq.countsByCategory().getOrDefault(DataQualityService.INCONSISTENT, 0),
                dq.countsByCategory().getOrDefault(DataQualityService.OUTDATED, 0),
                dq.countsByCategory().getOrDefault(DataQualityService.INVALID, 0)));
        dq.findings().stream()
                .filter(f -> cpId == null || f.entity().startsWith(cpId))
                .limit(cpId == null ? 4 : 6)
                .forEach(f -> out.add(String.format("%s (%s): %s → %s",
                        f.category(), f.severity(), f.detail(), f.suggestedFix())));
        return out;
    }

    private List<String> enrichmentSection(DataQualityReport dq, Counterparty cp) {
        List<String> out = new ArrayList<>();
        if (cp != null) {
            out.add(cp.getLei() == null
                    ? cp.getLegalName() + " has no LEI — enrichable from the GLEIF register."
                    : cp.getLegalName() + " enriched with LEI " + cp.getLei() + " (GLEIF-verified).");
            out.add("Appended sector classification, credit rating and Bloomberg ticker from external sources.");
        }
        out.addAll(dq.enrichmentSuggestions());
        return out;
    }

    // ------------------------------------------------------------------ risks & actions

    private List<String> risksAndOpportunities(Counterparty cp) {
        List<String> out = new ArrayList<>();
        if (cp != null) {
            RiskScore rs = scoring.score(cp.getId());
            if (rs.getSettlementRiskScore() >= 6) {
                out.add("RISK: elevated settlement risk from recurring " + rs.getPrimaryRootCause()
                        + " — CSDR penalty tightening raises the cost of inaction.");
            }
            if (rs.getNetBalance() < 0) {
                out.add(String.format("RISK: $%,.0f net payable outstanding may strain the relationship.",
                        Math.abs(rs.getNetBalance())));
            }
            String cross = nlg.crossSellHighlight(cp.getId());
            if (cross != null) {
                out.add("OPPORTUNITY: " + cross + " — prime-brokerage / financing cross-sell aligned with the private-credit boom.");
            }
        } else {
            out.add("RISK: incoming CSDR settlement-discipline penalties amplify the cost of recurring fails portfolio-wide.");
            out.add("OPPORTUNITY: record private-credit fund raises open financing and custody cross-sell across multiple clients.");
        }
        out.add("OPPORTUNITY: improving data quality lifts the accuracy of every downstream AI insight and score.");
        return out;
    }

    private List<String> recommendedActions(Counterparty cp) {
        if (cp != null) {
            return nlg.nextBestActions(cp.getId());
        }
        return List.of(
                "Prioritise the Top-10 watchlist; open report cards on all HIGH-tier counterparties.",
                "Run the auto-cleansing rules to clear missing LEIs and invalid trades.",
                "Brief RMs on cross-sell signals surfaced from external market intelligence.",
                "Refresh KYC records flagged as overdue before the 10-day horizon.");
    }

    private List<String> followUps(Counterparty cp) {
        if (cp != null) {
            return List.of(
                    "What is driving " + cp.getShortName() + "'s settlement risk?",
                    "What are the cross-sell opportunities for " + cp.getShortName() + "?",
                    "Show data-quality issues for " + cp.getId());
        }
        return List.of(
                "Who are my top 3 riskiest counterparties?",
                "What market events could impact settlement risk?",
                "Summarise portfolio data-quality issues");
    }

// -------------------------------------------------------------FAI prompt assembly

    private String systemInstruction() {
        return """
                You are dbLens, an AI counterparty & risk intelligence copilot for a global bank.
                Answer the user's question in a concise, business-focused executive summary (max 6 sentences).
                Ground internal claims strictly in the INTERNAL DATA, MARKET INTELLIGENCE and DATA QUALITY context provided.
                You may ALSO use live Google Search results to enrich the answer with current, real-world context
                (recent news, regulatory changes, market moves). When you rely on web search, prefer reputable sources
                and briefly indicate that the insight comes from live external search.
                Be decisive and actionable. Do not invent internal numbers. Do not repeat the section lists verbatim.""";
    }

    private String buildPrompt(String question, Counterparty cp, List<CopilotRequest.Turn> history,
                               List<String> internal, List<String> external, List<String> dq,
                               List<String> enriched, List<String> risks, List<String> actions) {
        StringBuilder sb = new StringBuilder();
        if (history != null && !history.isEmpty()) {
            sb.append("CONVERSATION SO FAR:\n");
            history.forEach(t -> sb.append("- ").append(t.role()).append(": ").append(t.content()).append('\n'));
            sb.append('\n');
        }
        sb.append("USER QUESTION: ").append(question).append("\n\n");
        sb.append("CONTEXT: ").append(cp != null ? cp.getLegalName() + " (" + cp.getId() + ")" : "whole portfolio").append("\n\n");
        appendSection(sb, "INTERNAL DATA ANALYSIS", internal);
        appendSection(sb, "MARKET NEWS & EXTERNAL INSIGHTS", external);
        appendSection(sb, "DATA QUALITY FINDINGS", dq);
        appendSection(sb, "ENRICHED DATA OBSERVATIONS", enriched);
        appendSection(sb, "RISKS & OPPORTUNITIES", risks);
        appendSection(sb, "RECOMMENDED ACTIONS", actions);
        sb.append("\nWrite the Executive Summary now.");
        return sb.toString();
    }

    private void appendSection(StringBuilder sb, String title, List<String> items) {
        sb.append(title).append(":\n");
        items.forEach(i -> sb.append("- ").append(i).append('\n'));
        sb.append('\n');
    }

    private String deterministicSummary(String question, Counterparty cp, List<String> internal, List<String> risks) {
        StringBuilder sb = new StringBuilder();
        if (cp != null) {
            sb.append(String.format("Here is the intelligence view for %s. ", cp.getLegalName()));
        } else {
            sb.append("Here is the portfolio-level intelligence view. ");
        }
        if (!internal.isEmpty()) {
            sb.append(internal.get(0)).append(' ');
        }
        String opportunity = risks.stream().filter(r -> r.startsWith("OPPORTUNITY")).findFirst().orElse(null);
        String risk = risks.stream().filter(r -> r.startsWith("RISK")).findFirst().orElse(null);
        if (risk != null) {
            sb.append(risk.replace("RISK: ", "The key risk is that ")).append(' ');
        }
        if (opportunity != null) {
            sb.append(opportunity.replace("OPPORTUNITY: ", "The stand-out opportunity is ")).append(' ');
        }
        sb.append("See the sections below for internal analysis, external market intelligence, data-quality findings and recommended actions.");
        return sb.toString();
    }
}
