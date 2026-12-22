package com.hackathon.dbess.dto;

/** Response for the on-demand AI summary endpoint. */
public record AiSummaryResponse(
        String counterpartyId,
        String audience,
        String summary,
        String provider
) {}
