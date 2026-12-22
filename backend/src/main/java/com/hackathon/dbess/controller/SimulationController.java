package com.hackathon.dbess.controller;

import com.hackathon.dbess.dto.SimulateFailRequest;
import com.hackathon.dbess.model.SettlementFail;
import com.hackathon.dbess.service.IntelligenceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/simulate")
@CrossOrigin
@Tag(name = "Simulation", description = "Trigger live settlement fails for the demo")
public class SimulationController {

    private final IntelligenceService intelligence;

    public SimulationController(IntelligenceService intelligence) {
        this.intelligence = intelligence;
    }

    @PostMapping("/fail")
    @Operation(summary = "Simulate a live incoming settlement fail",
            description = "Appends a fresh fail to the in-memory store, recomputes risk and pushes a plain-English "
                    + "alert to the Ops dashboard via SSE. Defaults to Meridian / SSI_MISMATCH.")
    public SettlementFail simulateFail(@RequestBody(required = false) SimulateFailRequest request) {
        return intelligence.simulateFail(request != null ? request
                        : new SimulateFailRequest(null, null, null, null));
    }
}
