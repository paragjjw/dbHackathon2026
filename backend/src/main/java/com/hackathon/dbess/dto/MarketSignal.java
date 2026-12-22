package com.hackathon.dbess.dto;

/**
 * A simulated real-time external intelligence item (market news, industry
 * development, economic event or regulatory signal) used to enrich Copilot
 * answers with an outside-in view alongside internal data.
 */
public record MarketSignal(
        String category,   // MARKET_NEWS | INDUSTRY | ECONOMIC | REGULATORY
        String headline,
        String detail,
        String sentiment,  // POSITIVE | NEUTRAL | NEGATIVE
        String source,
        String date) {
}
