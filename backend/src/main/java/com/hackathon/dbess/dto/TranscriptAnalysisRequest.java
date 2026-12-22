package com.hackathon.dbess.dto;

/** RM request to analyze an uploaded meeting transcript with AI. */
public record TranscriptAnalysisRequest(
        String counterpartyId,
        String transcript
) {}

