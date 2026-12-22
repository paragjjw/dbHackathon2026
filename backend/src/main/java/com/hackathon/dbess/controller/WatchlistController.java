package com.hackathon.dbess.controller;

import com.hackathon.dbess.dto.WatchlistRow;
import com.hackathon.dbess.service.IntelligenceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/watchlist")
@CrossOrigin
@Tag(name = "Watchlist", description = "Ops landing screen — Top-10 Risk Watchlist")
public class WatchlistController {

    private final IntelligenceService intelligence;

    public WatchlistController(IntelligenceService intelligence) {
        this.intelligence = intelligence;
    }

    @GetMapping("/top10")
    @Operation(summary = "Top-10 counterparty risk watchlist",
            description = "Returns the 10 highest-risk counterparties with live scores, trend, sparkline and urgent flags.")
    public List<WatchlistRow> top10() {
        return intelligence.top10Watchlist();
    }

    @GetMapping("/all")
    @Operation(summary = "Full counterparty watchlist (all counterparties, highest risk first)",
            description = "Returns every counterparty sorted by settlement risk descending.")
    public List<WatchlistRow> all() {
        return intelligence.allWatchlist();
    }
}
