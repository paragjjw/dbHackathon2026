package com.hackathon.dbess.model;

import com.hackathon.dbess.model.enums.KycState;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KycStatus {
    private String counterpartyId;
    private KycState state;
    private LocalDate lastReviewed;
    private LocalDate nextReviewDue;
    private boolean sanctionsHit;
}
