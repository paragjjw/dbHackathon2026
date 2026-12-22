package com.hackathon.dbess.model;

import com.hackathon.dbess.model.enums.ClaimDirection;
import com.hackathon.dbess.model.enums.ClaimStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Claim {
    private String claimId;
    private String counterpartyId;
    private LocalDate raisedDate;
    private ClaimDirection direction;   // RECEIVABLE (they owe us) / PAYABLE (we owe them)
    private double amount;              // positive magnitude in USD
    private ClaimStatus status;
    private String description;
}
