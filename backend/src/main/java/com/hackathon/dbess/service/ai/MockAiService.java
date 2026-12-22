package com.hackathon.dbess.service.ai;

import com.hackathon.dbess.model.enums.Audience;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Component
@Primary
@ConditionalOnProperty(name = "t10.ai.provider", havingValue = "mock", matchIfMissing = true)
public class MockAiService implements AiSummaryService {

    @Override
    public String generateSummary(Audience audience, String contextPrompt) {
        return contextPrompt;
    }

    @Override
    public String generate(String systemInstruction, String userPrompt, String deterministicFallback) {
        return deterministicFallback;
    }

    @Override
    public boolean live() {
        return false;
    }

    @Override
    public String provider() {
        return "MOCK (deterministic offline)";
    }
}
