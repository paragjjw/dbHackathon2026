package com.hackathon.dbess.model;

import com.hackathon.dbess.model.enums.FailReason;
import com.hackathon.dbess.model.enums.TradeStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Trade {
    private String tradeId;
    private String counterpartyId;
    private LocalDate tradeDate;
    private LocalDate valueDate;
    private String instrument;      // e.g. "US10Y", "AAPL", "EUR/USD"
    private String currency;
    private double notional;
    private TradeStatus status;
    private FailReason failReason;  // null when settled
}
