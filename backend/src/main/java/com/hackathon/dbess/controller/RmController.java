package com.hackathon.dbess.controller;

import com.hackathon.dbess.dto.ScheduleMeetingRequest;
import com.hackathon.dbess.dto.TranscriptAnalysisRequest;
import com.hackathon.dbess.dto.TranscriptAnalysisResponse;
import com.hackathon.dbess.dto.WatchlistRow;
import com.hackathon.dbess.model.Meeting;
import com.hackathon.dbess.service.MeetingService;
import com.hackathon.dbess.store.InMemoryDataStore;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** RM Dashboard: meetings management, counterparty book and AI transcript analysis. */
@RestController
@RequestMapping("/api/rm")
@CrossOrigin
@Tag(name = "RM Dashboard", description = "Meetings management, counterparty book and AI transcript analysis")
public class RmController {

    private final MeetingService meetings;
    private final InMemoryDataStore store;

    public RmController(MeetingService meetings, InMemoryDataStore store) {
        this.meetings = meetings;
        this.store = store;
    }

    @GetMapping("/managers")
    @Operation(summary = "List all relationship managers")
    public List<String> managers() {
        return store.relationshipManagers();
    }

    @GetMapping("/{rm}/meetings")
    @Operation(summary = "Meetings (past + upcoming) for an RM")
    public List<Meeting> meetings(@PathVariable String rm) {
        return meetings.meetingsForRm(rm);
    }

    @GetMapping("/{rm}/counterparties")
    @Operation(summary = "Counterparties managed by an RM, with live risk scores")
    public List<WatchlistRow> counterparties(@PathVariable String rm) {
        return meetings.counterpartiesForRm(rm);
    }

    @PostMapping("/meetings")
    @Operation(summary = "Schedule a new upcoming meeting")
    public Meeting schedule(@RequestBody ScheduleMeetingRequest request) {
        return meetings.scheduleMeeting(request);
    }

    @PostMapping("/transcript/analyze")
    @Operation(summary = "AI-analyse a meeting transcript into outcomes, action items, risks & follow-ups")
    public TranscriptAnalysisResponse analyzeTranscript(@RequestBody TranscriptAnalysisRequest request) {
        return meetings.analyzeTranscript(request);
    }
}

