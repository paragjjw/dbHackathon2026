import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  Audience,
  Counterparty,
  CopilotRequest,
  CopilotResponse,
  DataQualityReport,
  Meeting,
  MeetingOutcomeRequest,
  MeetingOutcomeResponse,
  ReportCard,
  RmBrief,
  ScheduleMeetingRequest,
  SettlementFail,
  TranscriptAnalysisRequest,
  TranscriptAnalysisResponse,
  WatchlistRow,
} from './models';

@Injectable({ providedIn: 'root' })
export class ApiService {
  private http = inject(HttpClient);
  private base = environment.apiBase;

  top10(): Observable<WatchlistRow[]> {
    return this.http.get<WatchlistRow[]>(`${this.base}/api/watchlist/top10`);
  }

  allWatchlist(): Observable<WatchlistRow[]> {
    return this.http.get<WatchlistRow[]>(`${this.base}/api/watchlist/all`);
  }

  counterparties(): Observable<Counterparty[]> {
    return this.http.get<Counterparty[]>(`${this.base}/api/counterparties`);
  }

  reportCard(id: string): Observable<ReportCard> {
    return this.http.get<ReportCard>(`${this.base}/api/counterparties/${id}/report-card`);
  }

  rmBrief(id: string): Observable<RmBrief> {
    return this.http.get<RmBrief>(`${this.base}/api/counterparties/${id}/rm-brief`);
  }

  aiSummary(id: string, audience: Audience): Observable<{ summary: string; provider: string }> {
    return this.http.get<{ summary: string; provider: string }>(
      `${this.base}/api/counterparties/${id}/ai-summary?audience=${audience}`,
    );
  }

  logMeetingOutcome(id: string, body: MeetingOutcomeRequest): Observable<MeetingOutcomeResponse> {
    return this.http.post<MeetingOutcomeResponse>(
      `${this.base}/api/counterparties/${id}/meeting-outcome`,
      body,

          );
        }

        simulateFail(counterpartyId?: string): Observable<SettlementFail> {
          return this.http.post<SettlementFail>(`${this.base}/api/simulate/fail`, { counterpartyId });
        }

        streamUrl(): string {
          return `${this.base}/api/stream/risk-events`;
        }

        copilotChat(body: CopilotRequest): Observable<CopilotResponse> {
          return this.http.post<CopilotResponse>(`${this.base}/api/copilot/chat`, body);
        }

        copilotSuggestions(): Observable<string[]> {
          return this.http.get<string[]>(`${this.base}/api/copilot/suggestions`);
        }

        dataQualityReport(): Observable<DataQualityReport> {
          return this.http.get<DataQualityReport>(`${this.base}/api/data-quality/report`);
        }

        // ---- RM Dashboard: meetings, counterparties, transcript AI ----
        rmManagers(): Observable<string[]> {
          return this.http.get<string[]>(`${this.base}/api/rm/managers`);
        }

        rmMeetings(rm: string): Observable<Meeting[]> {
          return this.http.get<Meeting[]>(`${this.base}/api/rm/${encodeURIComponent(rm)}/meetings`);
        }

        rmCounterparties(rm: string): Observable<WatchlistRow[]> {
          return this.http.get<WatchlistRow[]>(`${this.base}/api/rm/${encodeURIComponent(rm)}/counterparties`);
        }

        scheduleMeeting(body: ScheduleMeetingRequest): Observable<Meeting> {
          return this.http.post<Meeting>(`${this.base}/api/rm/meetings`, body);
        }

        analyzeTranscript(body: TranscriptAnalysisRequest): Observable<TranscriptAnalysisResponse> {
          return this.http.post<TranscriptAnalysisResponse>(`${this.base}/api/rm/transcript/analyze`, body);
        }
      }
