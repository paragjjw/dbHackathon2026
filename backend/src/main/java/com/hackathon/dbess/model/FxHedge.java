package com.hackathon.dbess.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FxHedge {
    private String hedgeId;
    private String counterpartyId;
    private String currencyPair;   // e.g. "EUR/USD"
    private double notional;
    private LocalDate expiry;
    private double markToMarket;   // USD, +/-
}
