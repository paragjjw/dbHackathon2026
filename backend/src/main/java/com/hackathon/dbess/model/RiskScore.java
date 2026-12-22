package com.hackathon.dbess.model;

import com.hackathon.dbess.model.enums.RiskTier;
import com.hackathon.dbess.model.enums.Trend;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RiskScore {
    private String counterpartyId;

    private int settlementRiskScore;      // 1-10
    private RiskTier riskTier;
    private int relationshipHealthScore;  // 1-10

    private String primaryRootCause;      // e.g. "SSI_MISMATCH"
    private double totalCost90d;           // USD
    private double netBalance;             // +receivable / -payable (USD)
    private String netBalanceDirection;   // THEY_OWE_US / WE_OWE_COUNTERPARTY / SETTLED
    private double creditRiskExposure;    // USD at risk ONLY when the counterparty owes us (>=0)
    private Trend trend;

    private List<String> urgentFlags;

    private List<RiskFactor> settlementFactors;    // 10-factor breakdown
    private List<RiskFactor> relationshipFactors;
}
