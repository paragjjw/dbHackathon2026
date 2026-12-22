package com.hackathon.dbess.dto;

import com.hackathon.dbess.model.RiskScore;
import com.hackathon.dbess.model.enums.ResolutionStatus;

import java.util.List;

/** One row of the Ops counterparty watchlist. */
public record WatchlistRow(
        int rank,
        String counterpartyId,
        String name,
        String type,
        String relationshipManager,
        int settlementRiskScore,
        String riskTier,
        int relationshipHealthScore,
        String trend,
        String primaryRootCause,
        double totalCost90d,
        double netBalance,
        String netBalanceDirection,
        List<Integer> failSparkline,   // weekly fail counts over the 10-week horizon
        List<String> urgentFlags,
        ResolutionStatus resolutionStatus,
        RiskScore riskScore
) {}
