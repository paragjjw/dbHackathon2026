package com.hackathon.dbess.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RiskFactor {
    private String name;           // e.g. "Settlement Fail Rate"
    private String source;         // one of the 10 data sources
    private double score;          // 0-10
    private int weightPct;         // contribution weight
    private double weightedPoints; // score * weightPct / 100
    private String rationale;      // plain-English explanation
}
