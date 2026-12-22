package com.hackathon.dbess.dto;

import java.util.List;
import java.util.Map;

/**
 * Portfolio-wide data-quality assessment produced by the DataQualityService.
 * Surfaces missing / duplicate / inconsistent / outdated / invalid records plus
 * auto-suggested cleansing rules and enrichment opportunities.
 */
public record DataQualityReport(
        int counterpartiesScanned,
        int recordsScanned,
        int completenessScorePct,
        int coverageScorePct,
        int qualityScorePct,
        Map<String, Integer> countsByCategory,
        List<Finding> findings,
        List<String> cleansingRules,
        List<String> enrichmentSuggestions) {

/** A single data-quality issue. Category is one of the five requirement buckets. */
public record Finding(
        String category,   // MISSING_VALUE | DUPLICATE | INCONSISTENT | OUTDATED | INVALID_INCOMPLETE
        String severity,   // HIGH | MEDIUM | LOW
        String entity,     // counterparty id / record ref
        String detail,
        String suggestedFix) {
}
}
