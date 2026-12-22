import { Injectable, computed, inject, signal } from '@angular/core';
import { ApiService } from './api.service';
import { CopilotResponse, CopilotTurn } from './models';

export interface ChatMessage {
  id: number;
  role: 'user' | 'assistant';
  text?: string;            // user message text
  response?: CopilotResponse; // assistant structured response
}

/**
 * Holds the floating Copilot's conversation state (signals) and talks to the
 * backend /api/copilot/chat endpoint. Keeps the last few turns as context so the
 * assistant can answer follow-up questions.
 */
@Injectable({ providedIn: 'root' })
export class CopilotService {
  private api = inject(ApiService);
  private seq = 0;

  readonly open = signal(false);
  readonly loading = signal(false);
  readonly messages = signal<ChatMessage[]>([]);
  readonly counterpartyId = signal<string | null>(null);

  readonly provider = computed(() => {
    const last = [...this.messages()].reverse().find((m) => m.response);
    return last?.response?.provider ?? '';
  });

  toggle(): void {
    this.open.update((v) => !v);
  }

  setContext(id: string | null): void {
    this.counterpartyId.set(id);
  }

  ask(question: string): void {
    const q = question.trim();
    if (!q || this.loading()) return;

    this.messages.update((m) => [...m, { id: ++this.seq, role: 'user', text: q }]);
    this.loading.set(true);

    const history: CopilotTurn[] = this.messages()
      .filter((m) => m.text || m.response)
      .slice(-6)
      .map((m) => ({
        role: m.role,
        content: m.role === 'user' ? (m.text ?? '') : (m.response?.executiveSummary ?? ''),
      }));

    this.api
      .copilotChat({ question: q, counterpartyId: this.counterpartyId(), history })
      .subscribe({
        next: (res) => {
          this.messages.update((m) => [...m, { id: ++this.seq, role: 'assistant', response: res }]);
                    this.loading.set(false);
                  },
                  error: () => {
                    this.messages.update((m) => [
                      ...m,
                      {
                        id: ++this.seq,
                        role: 'assistant',
                        text: 'The Copilot service is unavailable. Please ensure the backend is running on :8080.',
                      } as ChatMessage,
                    ]);
                    this.loading.set(false);
                  },
                });
            }

            clear(): void {
              this.messages.set([]);
            }
          }
