package com.hackathon.dbess.model;

import com.hackathon.dbess.model.enums.CounterpartyType;
import com.hackathon.dbess.model.enums.ResolutionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Counterparty {
    private String id;                 // e.g. MER-4471
    private String legalName;          // Meridian Capital Partners
    private String shortName;          // Meridian
    private String lei;                // Legal Entity Identifier (nullable — used by data-quality checks)
    private CounterpartyType type;
    private String domicile;           // e.g. "United Kingdom"
    private String relationshipManager;
    private String opsOwner;
    private LocalDate onboardedDate;
    private double aum;                // assets under management (USD)
    private double annualRevenueToBank;// USD
    private List<String> products;     // e.g. Prime Brokerage, FX, Custody
    private ResolutionStatus resolutionStatus;
}
