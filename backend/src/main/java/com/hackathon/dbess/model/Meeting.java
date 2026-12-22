package com.hackathon.dbess.model;

import com.hackathon.dbess.model.enums.MeetingStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * A relationship meeting between an RM and a counterparty. Past meetings can have
 * an outcome logged (optionally from an AI-analysed transcript); upcoming meetings
 * can be scheduled by the RM. Backs the RM Dashboard "Meetings" section.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Meeting {
    private String meetingId;
    private String counterpartyId;
    private String counterpartyName;
    private String rmName;
    private String title;
    private LocalDateTime scheduledAt;
    private MeetingStatus status;      // PAST / UPCOMING
    private boolean outcomeLogged;     // true once an outcome has been recorded
    private String outcomeSummary;     // populated when an outcome is logged
}

