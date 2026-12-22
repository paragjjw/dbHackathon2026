package com.hackathon.dbess.model.enums;

public enum FailReason {
    SSI_MISMATCH("Standing Settlement Instruction mismatch"),
    LATE_CONFIRMATION("Late trade confirmation"),
    INSUFFICIENT_FUNDS("Insufficient funds / pre-funding gap"),
    SECURITIES_UNAVAILABLE("Securities unavailable at custodian"),
    COUNTERPARTY_UNRESPONSIVE("Counterparty unresponsive");

    private final String description;
    FailReason(String d) { this.description = d; }
    public String getDescription() { return description; }
}
