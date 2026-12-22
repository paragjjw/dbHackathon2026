package com.hackathon.dbess.dto;

import jakarta.validation.constraints.NotBlank;

/** Payload logged by an RM after a client meeting — drives the feedback loop. */
public record MeetingOutcomeRequest(
        @NotBlank String rmName,
        @NotBlank String summary,
        @NotBlank String actionTaken,
        String meetingId            // optional — links the outcome to a scheduled past meeting
) {}
