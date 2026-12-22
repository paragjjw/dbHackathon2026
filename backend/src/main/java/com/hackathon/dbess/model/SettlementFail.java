package com.hackathon.dbess.model;

import com.hackathon.dbess.model.enums.FailReason;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SettlementFail {
    private String failId;
    private String counterpartyId;
    private String tradeId;
    private LocalDate failDate;
    private FailReason reason;
    private double notional;
    private double penaltyCost;   // CSDR-style penalty in USD
    private boolean resolved;
}
