package com.hackathon.dbess.dto;

import com.hackathon.dbess.model.CrmNote;
import com.hackathon.dbess.model.RiskScore;
import com.hackathon.dbess.model.enums.ResolutionStatus;

/** Result of logging a meeting outcome: the new note + recomputed risk. */
public record MeetingOutcomeResponse(
        String counterpartyId,
        String outcomeId,
        CrmNote createdNote,
        ResolutionStatus resolutionStatus,
        RiskScore updatedRiskScore
) {}
