package com.hackathon.dbess.dto;

import java.util.List;

/**
 * AI-generated structured analysis of a meeting transcript. Each list is presented
 * to the RM as a review/select/edit checklist before anything is logged.
 */
public record TranscriptAnalysisResponse(
        List<String> meetingOutcomes,
        List<String> keyDiscussionPoints,
        List<String> actionItems,
        List<String> risksAndConcerns,
        List<String> followUpRecommendations,
        String suggestedSummary,
        String suggestedActionTaken,
        String provider
) {}

