package com.hackathon.dbess.dto;

import com.hackathon.dbess.model.*;

import java.util.List;
import java.util.Map;

/** Ops-facing counterparty report card. */
public record ReportCard(
        Counterparty counterparty,
        RiskScore riskScore,
        List<SettlementFail> recentFails,
        List<Trade> failedTrades,                // dedicated Failed Trades section
        List<Claim> claims,                      // dedicated Claims section
        Map<String, Long> rootCauseBreakdown,   // for the donut chart
        List<Integer> failSparkline,
        List<String> anomalies,
        String aiSummary,
        String aiProvider,
        int dataSourceCount
) {}
