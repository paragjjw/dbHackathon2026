package com.hackathon.dbess.controller;

import com.hackathon.dbess.dto.*;
import com.hackathon.dbess.model.Counterparty;
import com.hackathon.dbess.model.enums.Audience;
import com.hackathon.dbess.service.IntelligenceService;
import com.hackathon.dbess.store.InMemoryDataStore;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/counterparties")
@CrossOrigin
@Tag(name = "Counterparty Intelligence", description = "Report cards, RM briefs, AI summaries and the feedback loop")
public class CounterpartyController {

    private final IntelligenceService intelligence;
    private final InMemoryDataStore store;

    public CounterpartyController(IntelligenceService intelligence, InMemoryDataStore store) {
        this.intelligence = intelligence;
        this.store = store;
    }

    @GetMapping
    @Operation(summary = "List all counterparties")
    public List<Counterparty> all() {
        return store.allCounterparties();
    }

    @GetMapping("/{id}/report-card")
    @Operation(summary = "Ops counterparty report card",
            description = "Full settlement risk report: score, failures, cost, root-cause breakdown, AI summary.")
    public ReportCard reportCard(@PathVariable String id) {
        return intelligence.reportCard(id);
    }

    @GetMapping("/{id}/rm-brief")
    @Operation(summary = "RM 360 pre-meeting brief",
            description = "Relationship health, urgent items, AI summary, Next Best Actions and cross-sell signal.")
    public RmBrief rmBrief(@PathVariable String id) {
        return intelligence.rmBrief(id);
    }

    @GetMapping("/{id}/ai-summary")
    @Operation(summary = "On-demand AI summary",
            description = "Audience-tailored narrative (OPS or RM) from the shared engine via Gemini or the mock.")
    public AiSummaryResponse aiSummary(@PathVariable String id,
                                       @RequestParam(defaultValue = "OPS") Audience audience) {
        String summary = intelligence.aiSummary(id, audience);
        return new AiSummaryResponse(id, audience.name(), summary, intelligence.aiProvider());
    }

    @PostMapping("/{id}/meeting-outcome")
    @Operation(summary = "Log a meeting outcome (close the loop)",
            description = "Mutates the in-memory store: appends a CRM note, sets resolution IN_PROGRESS, "
                    + "recomputes risk and pushes a live update to Ops dashboards.")
    public MeetingOutcomeResponse meetingOutcome(@PathVariable String id,
                                                 @Valid @RequestBody MeetingOutcomeRequest request) {
        return intelligence.logMeetingOutcome(id, request);
    }
}
