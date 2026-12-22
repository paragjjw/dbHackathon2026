package com.hackathon.dbess.service;

import com.hackathon.dbess.model.SettlementFail;
import com.hackathon.dbess.model.enums.FailReason;
import com.hackathon.dbess.store.InMemoryDataStore;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Flags recurring root causes in plain English (e.g. "3 SSI mismatches in 30d"). */
@Service
public class AnomalyDetectionService {

    private final InMemoryDataStore store;
    private static final LocalDate AS_OF = InMemoryDataStore.AS_OF;

    public AnomalyDetectionService(InMemoryDataStore store) {
        this.store = store;
    }

    public List<String> detect(String counterpartyId) {
        List<SettlementFail> fails = store.fails(counterpartyId);
        Map<FailReason, Long> byReason30 = fails.stream()
                .filter(f -> ChronoUnit.DAYS.between(f.getFailDate(), AS_OF) <= 30)
                .collect(Collectors.groupingBy(SettlementFail::getReason, Collectors.counting()));

        List<String> anomalies = new ArrayList<>();
        byReason30.forEach((reason, count) -> {
            if (count >= 3) {
                anomalies.add(String.format("Recurring anomaly: %d %s fails in the last 30 days.",
                        count, reason.getDescription()));
            } else if (count == 2) {
                anomalies.add(String.format("Emerging pattern: %d %s fails in the last 30 days.",
                        count, reason.getDescription()));
            }
        });
        return anomalies;
    }
}
