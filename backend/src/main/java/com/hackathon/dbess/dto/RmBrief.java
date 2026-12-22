package com.hackathon.dbess.dto;

import com.hackathon.dbess.model.*;

import java.util.List;

/** Relationship-Manager-facing 360 pre-meeting brief. */
public record RmBrief(
        Counterparty counterparty,
        String meetingHeader,
        RiskScore riskScore,
        List<String> urgentItems,
        String aiSummary,
        List<String> nextBestActions,
        String crossSellHighlight,
        List<CrmNote> recentNotes,
        List<FxHedge> hedges,
        List<Investment> investments,          // wider investments & exposures
        double grossClaimExposure,             // relationship exposure metric (USD)
        double totalInvestmentValue,           // sum of investment market values (USD)
        List<String> dataSources,
        String aiProvider
) {}
