import { Injectable, NgZone, inject, signal } from '@angular/core';
import { ApiService } from './api.service';

export interface RiskEvent {
  type: 'new-fail' | 'risk-updated' | 'connected';
  counterpartyId?: string;
  name?: string;
  reason?: string;
  plainEnglish?: string;
  settlementRiskScore?: number;
  relationshipHealthScore?: number;
  trend?: string;
  note?: string;
  at: number;
}

/** Live SSE feed from the backend risk stream. */
@Injectable({ providedIn: 'root' })
export class SseService {
  private api = inject(ApiService);
  private zone = inject(NgZone);
  private source?: EventSource;

  readonly connected = signal(false);
  readonly lastEvent = signal<RiskEvent | null>(null);

  connect(): void {
    if (this.source) return;
    const es = new EventSource(this.api.streamUrl());
    this.source = es;

    es.addEventListener('connected', () =>
      this.zone.run(() => this.connected.set(true)),
    );
    es.addEventListener('new-fail', (e) => this.emit('new-fail', e as MessageEvent));
    es.addEventListener('risk-updated', (e) => this.emit('risk-updated', e as MessageEvent));
    es.onerror = () => this.zone.run(() => this.connected.set(false));
  }

  private emit(type: RiskEvent['type'], e: MessageEvent): void {
    let data: any = {};
    try {
      data = JSON.parse(e.data);
    } catch {
      /* ignore */
    }
    this.zone.run(() => this.lastEvent.set({ type, at: Date.now(), ...data }));
  }

  disconnect(): void {
    this.source?.close();
    this.source = undefined;
    this.connected.set(false);
  }
}
