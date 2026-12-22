package com.hackathon.dbess.controller;

import com.hackathon.dbess.event.RiskEventPublisher;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/stream")
@CrossOrigin
@Tag(name = "Live Risk Feed", description = "Server-Sent Events stream of live risk updates")
public class RiskStreamController {

    private final RiskEventPublisher publisher;

    public RiskStreamController(RiskEventPublisher publisher) {
        this.publisher = publisher;
    }

    @GetMapping(value = "/risk-events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "Subscribe to the live risk-event stream (SSE)",
            description = "Emits 'new-fail' and 'risk-updated' events as the in-memory store changes.")
    public SseEmitter stream() {
        return publisher.subscribe();
    }
}
