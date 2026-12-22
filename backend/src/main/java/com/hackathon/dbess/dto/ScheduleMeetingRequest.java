package com.hackathon.dbess.dto;

/** RM request to schedule a new (upcoming) meeting with a counterparty. */
public record ScheduleMeetingRequest(
        String counterpartyId,
        String rmName,
        String title,
        String scheduledAt          // ISO-8601 local date-time, e.g. 2026-08-15T10:00
) {}

