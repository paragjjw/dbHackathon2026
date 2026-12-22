package com.hackathon.dbess.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * An investment / holding / exposure position the counterparty holds with the bank
 * (beyond FX hedges) — e.g. prime-brokerage financing, securities lending, structured
 * notes, bonds or equity positions. Powers the RM Report "Investments & Exposures" view.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Investment {
    private String investmentId;
    private String counterpartyId;
    private String product;        // e.g. "Prime Brokerage Financing"
    private String category;       // e.g. "Financing", "Securities Lending", "Fixed Income", "Equity", "Structured"
    private String currency;
    private double notional;       // gross position size (USD)
    private double marketValue;    // current market value (USD)
    private double unrealizedPnl;  // +/- USD
}

