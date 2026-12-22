package com.hackathon.dbess.model;

import com.hackathon.dbess.model.enums.NewsSentiment;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MarketNews {
    private String newsId;
    private String counterpartyId;
    private LocalDate date;
    private String headline;
    private NewsSentiment sentiment;
    private boolean crossSellSignal;
}
