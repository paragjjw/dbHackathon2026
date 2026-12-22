package com.hackathon.dbess.dto;

import java.util.List;

/**
 * Structured Copilot answer. The executive summary is authored by Google Gemini
 * (or the deterministic mock offline); the remaining sections are grounded in the
 * internal engine, external market intelligence and the data-quality assessment.
 * Mirrors the required 7-section response contract.
 */
public record CopilotResponse(
        String question,
        String counterpartyId,
        String executiveSummary,             // 1. Executive Summary
        List<String> internalDataAnalysis,   // 2. Internal Data Analysis
        List<String> marketNewsExternal,     // 3. Market News & External Insights
        List<String> dataQualityFindings,    // 4. Data Quality Findings
        List<String> enrichedDataObservations,// 5. Enriched Data Observations
        List<String> risksAndOpportunities,  // 6. Risks & Opportunities
        List<String> recommendedActions,     // 7. Recommended Actions
        List<String> suggestedFollowUps,
        String provider,
        boolean live,
        String generatedAt) {
}
