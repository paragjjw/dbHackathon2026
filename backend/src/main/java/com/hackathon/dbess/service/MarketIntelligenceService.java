package com.hackathon.dbess.service;

import com.hackathon.dbess.dto.MarketSignal;
import com.hackathon.dbess.model.Counterparty;
import com.hackathon.dbess.model.MarketNews;
import com.hackathon.dbess.store.InMemoryDataStore;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Simulated external market-intelligence connector. Represents the "search and
 * incorporate real-time market news, industry developments and economic events"
 * capability. Deterministic so the demo works fully offline; when Gemini is live
 * these signals are passed as grounding context for an outside-in view.
 */
@Service
public class MarketIntelligenceService {
    private final InMemoryDataStore store;


    public MarketIntelligenceService(InMemoryDataStore store) {
        this.store = store;
    }

    /** Macro / industry / economic signals relevant across the whole portfolio. */
    public List<MarketSignal> macroSignals() {
        List<MarketSignal> out = new ArrayList<>();
        out.add(new MarketSignal("ECONOMIC",
                "Fed holds rates; signals two cuts into H2 2026",
                "Rate-cut expectations lift risk appetite and prime-brokerage financing demand across hedge-fund clients.",
                "POSITIVE", "Reuters", "2026-07-22"));
        out.add(new MarketSignal("REGULATORY",
                "CSDR settlement-discipline penalties tighten from Aug 2026",
                "Higher cash penalties for settlement fails raise the cost of recurring SSI mismatches — direct read-through to Ops risk.",
                "NEGATIVE", "ESMA Bulletin", "2026-07-20"));
        out.add(new MarketSignal("INDUSTRY",
                "Private-credit AUM hits record; funds accelerate capital raises",
                "Multiple counterparties expanding credit strategies — cross-sell window for financing and custody mandates.",
                "POSITIVE", "Bloomberg", "2026-07-19"));
        out.add(new MarketSignal("MARKET_NEWS",
                "USD strengthens on hawkish minutes; EUR/USD tests 1.06",
                "FX volatility elevates mark-to-market swings on open hedges — monitor near-dated expiries.",
                "NEUTRAL", "FT Markets", "2026-07-21"));
        return out;
    }

    /** Counterparty-scoped external signals blending internal news with an outside view. */
    public List<MarketSignal> signalsFor(String counterpartyId) {
        List<MarketSignal> out = new ArrayList<>();
        Counterparty cp = store.counterparty(counterpartyId);
        if (cp == null) {
            return macroSignals();
        }
        for (MarketNews n : store.news(counterpartyId)) {
            out.add(new MarketSignal(
                    n.isCrossSellSignal() ? "INDUSTRY" : "MARKET_NEWS",n.getHeadline(),
                    n.isCrossSellSignal()
                            ? "Cross-sell signal detected — aligns with rising private-credit and financing demand."
                            : "Company-level development tracked against the relationship.",
                    n.getSentiment().name(), "News Wire", String.valueOf(n.getDate())));
        }
        // Blend in the two most relevant macro signals for a comprehensive view.
        List<MarketSignal> macro = macroSignals();
        out.add(macro.get(1)); // CSDR penalties — settlement relevance
        out.add(macro.get(2)); // private-credit raises — cross-sell relevance
        return out;
    }
}

