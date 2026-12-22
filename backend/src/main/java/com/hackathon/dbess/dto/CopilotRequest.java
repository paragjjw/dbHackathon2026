package com.hackathon.dbess.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

/**
 * A natural-language question posed to the dbLens AI Copilot. An optional
 * counterparty id scopes the analysis; optional history carries prior turns so the
 * assistant can answer contextual follow-ups.
 */
public record CopilotRequest(
        @NotBlank String question,
        String counterpartyId,
        List<Turn> history) {

    /** One prior conversational turn. role = "user" | "assistant". */
    public record Turn(String role, String content) {
    }
}
