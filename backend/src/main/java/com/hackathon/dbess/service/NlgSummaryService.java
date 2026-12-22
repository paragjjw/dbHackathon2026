package com.hackathon.dbess.service;

import com.hackathon.dbess.model.*;
import com.hackathon.dbess.model.enums.Audience;
import com.hackathon.dbess.model.enums.KycState;
import com.hackathon.dbess.model.enums.NewsSentiment;
import com.hackathon.dbess.service.ai.AiSummaryService;
import com.hackathon.dbess.store.InMemoryDataStore;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Natural-language generation layer. Assembles rich, audience-specific cont
*/

@Service
public class NlgSummaryService {

    private final InMemoryDataStore store;
    private final RiskScoringService scoring;
    private final AnomalyDetectionService anomalies;
    private final AiSummaryService ai;

    public NlgSummaryService(InMemoryDataStore store, RiskScoringService scoring, AnomalyDetectionService anomalies, AiSummaryService ai) {
        this.store = store;
        this.scoring = scoring;
        this.anomalies = anomalies;
        this.ai = ai;
    }


    public String provider() {
        return ai.provider();
    }

    public String summarize(String counterpartyId, Audience audience) {
     String context = audience == Audience.OPS
     ? opsNarrative(counterpartyId)
     : rmNarrative(counterpartyId);
     return ai.generateSummary(audience, context);
     }

 // ------------------------------------------------------------------ OPS

 public String opsNarrative(String id) {
 Counterparty cp = store.counterparty(id);
 RiskScore rs = scoring.score(id);
 StringBuilder sb = new StringBuilder();
 sb.append(String.format("%s (%s) — Settlement Risk %d/10 (%s), trend %s.%n",
 cp.getLegalName(), cp.getId(), rs.getSettlementRiskScore(), rs.getRiskTier(), rs.getTrend()));
     sb.append(String.format("Primary root cause: %s. $%,.0f in settlement penalties over the last 90 days.%n",
             rs.getPrimaryRootCause(), rs.getTotalCost90d()));
     if (rs.getNetBalance() != 0) {
         sb.append(String.format("Net %s of $%,.0f outstanding.%n",
                 rs.getNetBalance() < 0 ? "payable" : "receivable", Math.abs(rs.getNetBalance())));
     }
     List<String> ano = anomalies.detect(id);
     if (!ano.isEmpty()) {
         sb.append(String.join(" ", ano)).append(System.lineSeparator());
     }
     if (!rs.getUrgentFlags().isEmpty()) {
         sb.append("Urgent: ").append(String.join("; ", rs.getUrgentFlags())).append(".");
     }
     return sb.toString().trim();
 }

    // ------------------------------------------------------------------ RM

    public String rmNarrative(String id) {
        Counterparty cp = store.counterparty(id);
        RiskScore rs = scoring.score(id);
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%s — Relationship Health %d/10.%n", cp.getLegalName(),
                rs.getRelationshipHealthScore()));
        sb.append(String.format("Strategically important %s client (%s, $%,.1fB AUM, $%,.1fM annual revenue).%n",
                cp.getType().name().toLowerCase().replace('_', ' '), cp.getDomicile(),
                cp.getAum() / 1_000_000_000d, cp.getAnnualRevenueToBank() / 1_000_000d));
        if (rs.getSettlementRiskScore() >= 6) {
            sb.append(String.format("Relationship is currently strained by settlement issues (%s, risk %d/10).%n",
                    rs.getPrimaryRootCause(), rs.getSettlementRiskScore()));
        }
        String pain = latestNegativeNote(id);
        if (pain != null) {
            sb.append("Client voice: \"").append(pain).append("\"").append(System.lineSeparator());
        }
        String cross = crossSellHighlight(id);
        if (cross != null) {
            sb.append("Opportunity: ").append(cross).append(System.lineSeparator());
        }
        sb.append("Approach: lead with empathy on the operational issue, then pivot to the growth opportunity.");
        return sb.toString().trim();
    }

    public List<String> nextBestActions(String id) {
        RiskScore rs = scoring.score(id);
        KycStatus kyc = store.kyc(id);
        List<String> actions = new ArrayList<>();

        if (rs.getSettlementRiskScore() >= 6) {
            actions.add(String.format("Acknowledge the recent %s settlement issues and share the remediation plan",
                    rs.getPrimaryRootCause()));
            actions.add("Offer a dedicated settlement point-of-contact");
        }
        String cross = crossSellHighlight(id);
        if (cross != null) {
            actions.add("Introduce prime-brokerage financing to support their growth plans");
        }
        if (kyc != null && kyc.getState() == KycState.REVIEW_DUE) {
            actions.add("Confirm the KYC refresh ahead of the " + kyc.getNextReviewDue() + " review");
        }
        if (rs.getNetBalance() < 0) {
            actions.add(String.format("Resolve the $%,.0f net payable to rebuild trust",
                    Math.abs(rs.getNetBalance())));
        }
        if (actions.isEmpty()) {
            actions.add("Reaffirm the relationship and explore new mandates");
        }
        return actions;
    }

    public String crossSellHighlight(String id) {
        return store.news(id).stream()
                .filter(MarketNews::isCrossSellSignal)
                .map(MarketNews::getHeadline)
                .findFirst()
                .orElse(null);
    }

    private String latestNegativeNote(String id) {
        return store.notes(id).stream()
                .filter(n -> n.getSentiment() == NewsSentiment.NEGATIVE)
                .max((a, b) -> a.getTimestamp().compareTo(b.getTimestamp()))
                .map(CrmNote::getText)
                .orElse(null);
    }
}
