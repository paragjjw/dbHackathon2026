package com.hackathon.dbess.dto;

import com.hackathon.dbess.model.enums.FailReason;

/** Trigger a live incoming settlement fail for the demo. */
public record SimulateFailRequest(
        String counterpartyId,
        FailReason reason,
        Double notional,
        Double penaltyCost
) {}
