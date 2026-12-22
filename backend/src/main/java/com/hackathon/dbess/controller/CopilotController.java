
        package com.hackathon.dbess.controller;

        import com.hackathon.dbess.dto.CopilotRequest;
        import com.hackathon.dbess.dto.CopilotResponse;
        import com.hackathon.dbess.dto.DataQualityReport;
        import com.hackathon.dbess.service.CopilotService;
        import com.hackathon.dbess.service.DataQualityService;
        import io.swagger.v3.oas.annotations.Operation;
        import io.swagger.v3.oas.annotations.tags.Tag;
        import jakarta.validation.Valid;
        import org.springframework.web.bind.annotation.*;

        import java.util.List;

        /**
         * Conversational AI Copilot + Data Quality endpoints. Powered by Google Gemini
         * (primary) with a deterministic offline fallback. Combines internal data,
         * external market intelligence and data-quality analysis into structured answers.
         */
        @RestController
        @RequestMapping("/api")
        @CrossOrigin
        @Tag(name = "Copilot", description = "Gemini-powered AI assistant, data quality & enrichment")
        public class CopilotController {

            private final CopilotService copilot;
            private final DataQualityService dataQuality;

            public CopilotController(CopilotService copilot, DataQualityService dataQuality) {
                this.copilot = copilot;
                this.dataQuality = dataQuality;
            }

            @PostMapping("/copilot/chat")
            @Operation(summary = "Ask the dbLens AI Copilot a natural-language question",
                    description = "Returns a structured 7-section answer (executive summary, internal analysis, "
                            + "market intelligence, data quality, enrichment, risks & opportunities, recommended actions). "
                            + "Optionally scope with counterpartyId and pass prior turns for contextual follow-ups.")
            public CopilotResponse chat(@Valid @RequestBody CopilotRequest request) {
                return copilot.answer(request);
            }

            @GetMapping("/copilot/suggestions")
            @Operation(summary = "Starter prompts for the chat widget")
            public List<String> suggestions() {
                return List.of(
                        "Who are my top riskiest counterparties?",
                        "Give me a full brief on Meridian Capital Partners",
                        "What market events could impact settlement risk?",
                        "Summarise portfolio data-quality issues",
                        "Where are the biggest cross-sell opportunities?");
            }

            @GetMapping("/data-quality/report")
            @Operation(summary = "Portfolio data-quality & enrichment report",
                    description = "Scans all datasets for missing, duplicate, inconsistent, outdated and invalid records; "
                    + "returns completeness/coverage/quality scores plus auto-suggested cleansing and enrichment rules.")
            public DataQualityReport dataQualityReport() {
                return dataQuality.report();
            }
        }
