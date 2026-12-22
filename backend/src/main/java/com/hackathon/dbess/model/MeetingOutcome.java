package com.hackathon.dbess.model;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MeetingOutcome {
    private String outcomeId;
    private String counterpartyId;

    @NotBlank
    private String rmName;

    @NotBlank
    private String summary;        // what was discussed / agreed

    @NotBlank
    private String actionTaken;    // e.g. "SSI fix scheduled"

    private LocalDateTime loggedAt;
}
