package com.hackathon.dbess.service;

import com.hackathon.dbess.dto.ScheduleMeetingRequest;
import com.hackathon.dbess.dto.TranscriptAnalysisRequest;
import com.hackathon.dbess.dto.TranscriptAnalysisResponse;
import com.hackathon.dbess.dto.WatchlistRow;
import com.hackathon.dbess.model.Counterparty;
import com.hackathon.dbess.model.Meeting;
import com.hackathon.dbess.model.RiskScore;
import com.hackathon.dbess.model.enums.MeetingStatus;
import com.hackathon.dbess.service.ai.AiSummaryService;
import com.hackathon.dbess.store.InMemoryDataStore;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class MeetingService {

        private final InMemoryDataStore store;
        private final RiskScoringService scoring;
        private final AiSummaryService ai;

            public MeetingService(InMemoryDataStore store, RiskScoringService scoring, AiSummaryService ai) {
                this.store = store;
                this.scoring = scoring;
                this.ai = ai;
            }

            public List<Meeting> meetingsForRm(String rm) {
    List<Meeting> list = new ArrayList<>(store.meetingsByRm(rm));
    list.sort(Comparator.comparing(Meeting::getScheduledAt).reversed());
    return list;
}

public Meeting scheduleMeeting(ScheduleMeetingRequest req) {
    Counterparty cp = store.counterparty(req.counterpartyId());
    if (cp == null) {
        throw new IllegalArgumentException("Unknown counterparty: " + req.counterpartyId());
    }
    LocalDateTime at = req.scheduledAt() != null && !req.scheduledAt().isBlank()
            ? LocalDateTime.parse(req.scheduledAt())
            : LocalDateTime.now().plusDays(7);
    MeetingStatus status = at.isBefore(LocalDateTime.of(InMemoryDataStore.AS_OF, java.time.LocalTime.MIDNIGHT))
            ? MeetingStatus.PAST : MeetingStatus.UPCOMING;
    Meeting m = Meeting.builder()
            .meetingId(store.nextId("MTG"))
            .counterpartyId(cp.getId())
            .counterpartyName(cp.getLegalName())
            .rmName(req.rmName() != null ? req.rmName() : cp.getRelationshipManager())
            .title(req.title() != null && !req.title().isBlank() ? req.title() : "Relationship meeting")
            .scheduledAt(at)
            .status(status)
            .outcomeLogged(false)
            .build();
    store.addMeeting(m);
    return m;
}

    /** Counterparties managed by this RM, enriched with live risk scores. */
    public List<WatchlistRow> counterpartiesForRm(String rm) {
        List<WatchlistRow> rows = new ArrayList<>();
        int rank = 1;
        List<Counterparty> cps = store.counterpartiesByRm(rm);
        cps.sort(Comparator.comparingInt((Counterparty c) -> scoring.score(c.getId()).getSettlementRiskScore()).reversed());
        for (Counterparty cp : cps) {
            RiskScore rs = scoring.score(cp.getId());
            rows.add(new WatchlistRow(
                    rank++, cp.getId(), cp.getLegalName(), cp.getType().name(), cp.getRelationshipManager(),
                    rs.getSettlementRiskScore(), rs.getRiskTier().name(), rs.getRelationshipHealthScore(),
                    rs.getTrend().name(), rs.getPrimaryRootCause(), rs.getTotalCost90d(),
                    rs.getNetBalance(), rs.getNetBalanceDirection(),
                    List.of(), rs.getUrgentFlags(), cp.getResolutionStatus(), rs));
        }
        return rows;
    }

    // ------------------------------------------------------------------ transcript AI analysis

    public TranscriptAnalysisResponse analyzeTranscript(TranscriptAnalysisRequest req) {
        String transcript = req.transcript() == null ? "" : req.transcript().trim();
        List<String> sentences = splitSentences(transcript);

        List<String> outcomes = new ArrayList<>();
        List<String> keyPoints = new ArrayList<>();
        List<String> actions = new ArrayList<>();
        List<String> risks = new ArrayList<>();
        List<String> followUps = new ArrayList<>();

        for (String s : sentences) {
            String l = s.toLowerCase(Locale.ROOT);
            boolean categorized = false;
            if (containsAny(l, "agreed", "decided", "concluded", "resolved", "confirmed", "committed", "signed off")) {
                outcomes.add(s);
                categorized = true;
            }
            if (containsAny(l, "risk", "concern", "issue", "delay", "fail", "penalty", "problem",
                    "frustrat", "escalat", "complaint", "breach", "exposure")) {
                risks.add(s);
                categorized = true;
            }
            if (containsAny(l, "follow up", "follow-up", "next meeting", "revisit", "circle back",
                    "reconnect", "check back", "reconvene")) {
                followUps.add(s);
                categorized = true;
            }
            if (containsAny(l, "will ", "action", "to do", "send", "schedule", "prepare", "provide",
                    "arrange", "set up", "draft", "share", "deliver", "chase", "raise")) {
                actions.add(s);
                categorized = true;
                }
            if (!categorized) {
                keyPoints.add(s);
            }
        }

        if (outcomes.isEmpty() && !sentences.isEmpty()) {
            outcomes.add(sentences.get(0));
        }
        keyPoints = keyPoints.stream().limit(6).collect(java.util.stream.Collectors.toList());

        String suggestedSummary = buildSummary(req.counterpartyId(), outcomes, keyPoints);
        String suggestedActionTaken = actions.isEmpty() ? "Follow up on discussion points" : actions.get(0);

        return new TranscriptAnalysisResponse(
                dedupeLimit(outcomes, 6), keyPoints, dedupeLimit(actions, 8),
                dedupeLimit(risks, 6), dedupeLimit(followUps, 6),
                suggestedSummary, truncate(suggestedActionTaken, 120), ai.provider());
    }

    private String buildSummary(String counterpartyId, List<String> outcomes, List<String> keyPoints) {
        StringBuilder ctx = new StringBuilder();
        if (!outcomes.isEmpty()) ctx.append(String.join(" ", outcomes.subList(0, Math.min(2, outcomes.size()))));
        if (ctx.length() == 0 && !keyPoints.isEmpty()) ctx.append(keyPoints.get(0));
        String deterministic = ctx.length() == 0 ? "Meeting held; see discussion points and action items." : ctx.toString();
        if (!ai.live()) {
            return truncate(deterministic, 240);
        }
        String system = "You are an RM assistant. Summarise the meeting in 1-2 crisp sentences for a CRM note.";
        String prompt = "Counterparty: " + counterpartyId + "\nKey outcomes/points:\n- "
                + String.join("\n- ", outcomes.isEmpty() ? keyPoints : outcomes)
                + "\n\nWrite the concise summary.";
        return truncate(ai.generate(system, prompt, deterministic), 300);
    }

    // ------------------------------------------------------------------ helpers

    private List<String> splitSentences(String text) {
        List<String> out = new ArrayList<>();
        for (String line : text.split("\\r?\\n")) {
            for (String part : line.split("(?<=[.!?])\\s+")) {
                String s = part.trim().replaceAll("\\s+", " ");
                // strip speaker labels like "RM:" / "Client:"
                s = s.replaceFirst("^[A-Za-z ]{1,20}:\\s*", "");
                if (s.length() >= 8) {
                    out.add(s.endsWith(".") || s.endsWith("!") || s.endsWith("?") ? s : s + ".");
                }
            }
        }
        return out;
    }

    private boolean containsAny(String haystack, String... needles) {
        return Arrays.stream(needles).anyMatch(haystack::contains);
    }

    private List<String> dedupeLimit(List<String> items, int limit) {
        return items.stream().distinct().limit(limit).collect(java.util.stream.Collectors.toList());
    }

    private String truncate(String s, int max) {
        if (s == null) return "";
        s = s.trim();
        return s.length() <= max ? s : s.substring(0, max - 1).trim() + "…";
    }
}


