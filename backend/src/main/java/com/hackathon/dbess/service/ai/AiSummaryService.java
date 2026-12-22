package com.hackathon.dbess.service.ai;

import com.hackathon.dbess.model.enums.Audience;

public interface AiSummaryService {
    String generateSummary(Audience audience, String contextPrompt);

    String generate(String systemInstruction, String userPrompt, String deterministicFallback);

    /** True when a live external model (e.g. Gemini) is actually reachable/configured. */
    boolean live();

    /** Identifier for the active provider (surfaced in the API for demo transparency). */
    String provider();
}
