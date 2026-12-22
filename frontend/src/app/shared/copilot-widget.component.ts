import { CommonModule } from '@angular/common';
import {
  AfterViewChecked,
  Component,
  ElementRef,
  Signal,
  ViewChild,
  WritableSignal,
  computed,
  inject,
  signal,
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import { toObservable } from '@angular/core/rxjs-interop';
import { ApiService } from '../core/api.service';
import { CopilotService } from '../core/copilot.service';
import { CopilotResponse } from '../core/models';

interface Section {
  title: string;
  icon: string;
  items: string[];
}

/**
 * dbLens floating AI Copilot widget. Fixed bottom-right, expands into a
 * conversational panel. Renders Vertex AI (Gemini)-authored answers in the structured
 * 7-section format (executive summary + internal / market / data-quality /
 * enrichment / risks / actions) and supports contextual follow-up questions.
 */
@Component({
  selector: 'app-copilot-widget',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <!-- Launcher -->
    @if (!copilot.open()) {
      <button
        class="fixed bottom-5 right-5 z-50 flex items-center gap-2 rounded-full bg-db-red hover:bg-db-redDark
               text-white pl-4 pr-5 py-3 font-semibold shadow-2xl animate-pop group"
        (click)="copilot.toggle()">
        <span class="relative flex h-2.5 w-2.5">
          <span class="animate-ping absolute inline-flex h-full w-full rounded-full bg-white/70"></span>
          <span class="relative inline-flex rounded-full h-2.5 w-2.5 bg-white"></span>
        </span>
        <span>✨ Ask dbLens</span>
      </button>
    }

    <!-- Panel -->
    @if (copilot.open()) {
      <div class="fixed bottom-5 right-5 z-50 w-[420px] max-w-[calc(100vw-2.5rem)] flex flex-col
                  glass animate-pop overflow-hidden" style="height: min(78vh, 720px)">
        <!-- Header -->
        <div class="flex items-center justify-between px-4 py-3 border-b border-db-line bg-db-panel2/60">
          <div class="flex items-center gap-2.5">
            <span class="w-8 h-8 rounded-lg bg-db-red flex items-center justify-center text-white text-sm font-extrabold">AI</span>
            <div>
              <div class="text-sm font-bold text-white leading-none">dbLens Copilot</div>
              <div class="text-[10px] text-slate-400 mt-1 flex items-center gap-1">
                <span class="w-1.5 h-1.5 rounded-full"
                      [style.background]="provider().includes('VERTEX') || provider().includes('GEMINI') ? '#22c55e' : '#eab308'"></span>
                {{ provider() || 'Vertex AI + 10-Factor Engine' }}
              </div>
            </div>
          </div>
          <div class="flex items-center gap-1">
            @if (copilot.messages().length) {
              <button class="text-slate-500 hover:text-white text-xs px-2 py-1" title="Clear chat" (click)="copilot.clear()">Clear</button>
            }
            <button class="text-slate-400 hover:text-white text-lg leading-none px-2" (click)="copilot.toggle()">✕</button>
          </div>
        </div>

        <!-- Messages -->
        <div #scroll class="flex-1 overflow-y-auto px-4 py-4 space-y-4">
          @if (!copilot.messages().length) {
            <div class="text-center mt-6">
              <div class="text-4xl mb-2">🧭</div>
              <div class="text-sm font-semibold text-white">Your AI decision-support copilot</div>
              <div class="text-xs text-slate-400 mt-1 px-4">
                Ask about counterparty risk, market intelligence, data quality or cross-sell opportunities.
                Answers fuse internal data with real-time external signals.
              </div>
            </div>
          }

          @for (m of copilot.messages(); track m.id) {
            @if (m.role === 'user') {
              <div class="flex justify-end">
                <div class="max-w-[85%] rounded-2xl rounded-br-sm bg-db-red text-white px-3.5 py-2 text-sm">{{ m.text }}</div>
              </div>
            } @else if (m.response) {
              <div class="space-y-2.5">
                <!-- Executive summary -->
                <div class="rounded-2xl rounded-bl-sm bg-white/5 border border-db-line px-3.5 py-3">
                  <div class="label mb-1 flex items-center gap-1.5">Executive Summary</div>
                  <div class="text-sm text-slate-200 leading-relaxed">{{ m.response.executiveSummary }}</div>
                </div>

                <!-- Structured sections -->
                @for (s of sections(m.response); track s.title) {
                  @if (s.items.length) {
                    <details class="group rounded-xl bg-db-panel2/50 border border-db-line overflow-hidden">
                      <summary class="cursor-pointer list-none px-3.5 py-2 flex items-center justify-between text-xs font-semibold text-white select-none">
                        <span class="flex items-center gap-1.5">{{ s.icon }} {{ s.title }}</span>
                        <span class="text-slate-500 group-open:rotate-180 transition">▾</span>
                      </summary>
                      <ul class="px-3.5 pb-3 pt-0.5 space-y-1.5">
                        @for (it of s.items; track it) {
                          <li class="text-xs text-slate-300 leading-relaxed flex gap-1.5">
                            <span class="text-db-red mt-0.5">•</span><span>{{ it }}</span>
                          </li>
                        }
                      </ul>
                    </details>
                  }
                }

                <!-- Follow-up chips -->
                @if (m.response.suggestedFollowUps.length) {
                  <div class="flex flex-wrap gap-1.5 pt-0.5">
                    @for (f of m.response.suggestedFollowUps; track f) {
                      <button class="chip !text-[11px] hover:bg-white/10 text-left" (click)="send(f)">{{ f }}</button>
                    }
                  </div>
                }
              </div>
            } @else {
              <div class="flex justify-start">
                <div class="max-w-[85%] rounded-2xl rounded-bl-sm bg-white/5 border border-db-line text-warn px-3.5 py-2 text-sm">
                  {{ m.text }}
                </div>
              </div>
            }
          }

          @if (copilot.loading()) {
            <div class="flex items-center gap-1.5 text-slate-400 text-xs px-1">
              <span class="w-1.5 h-1.5 bg-slate-400 rounded-full animate-bounce"></span>
              <span class="w-1.5 h-1.5 bg-slate-400 rounded-full animate-bounce"></span>
              <span class="w-1.5 h-1.5 bg-slate-400 rounded-full animate-bounce"></span>
              <span class="ml-1">Analyzing internal data + market intelligence…</span>
            </div>
          }
        </div>

        <!-- Suggestions (empty state) -->
        @if (!copilot.messages().length && suggestions().length) {
          <div class="px-4 pb-2 flex flex-wrap gap-1.5">
            @for (s of suggestions(); track s) {
              <button class="chip !text-[11px] hover:bg-white/10 text-left" (click)="send(s)">{{ s }}</button>
            }
          </div>
        }

        <!-- Input -->
        <div class="p-3 border-t border-db-line bg-db-panel2/60 flex items-end gap-2">
          <textarea
            #input
            rows="1"
            [(ngModel)]="draft"
            (keydown.enter)="$event.preventDefault(); send(draft)"
            placeholder="Ask a question or paste a questionnaire…"
            class="flex-1 resize-none rounded-lg bg-black/30 border border-db-line
                   px-3 py-2 text-sm text-white
                   placeholder:text-slate-500
                   focus:outline-none
                   focus:border-slate-500
                   max-h-28"></textarea>

          <button
            class="btn-red !py-2 !px-3"
            [disabled]="!draft.trim() || copilot.loading()"
            (click)="send(draft)">
            ➤
          </button>
        </div>
      </div>
    }
  `,
})
export class CopilotWidgetComponent implements AfterViewChecked {
  copilot = inject(CopilotService);
  private api = inject(ApiService);

  @ViewChild('scroll') scroll?: ElementRef<HTMLDivElement>;

  draft = '';

  suggestions: WritableSignal<string[]> = signal<string[]>([]);

  provider: Signal<string> = computed((): string => this.copilot.provider());

  private lastCount = 0;

  constructor() {
    this.api.copilotSuggestions().subscribe({
      next: (s: string[]): void => this.suggestions.set(s),
      error: (): void => this.suggestions.set([]),
    });

    // auto-scroll when messages change
    toObservable(this.copilot.messages).subscribe((): void =>
      queueMicrotask((): void => this.scrollDown()),
    );
  }

  ngAfterViewChecked(): void {
    if (this.copilot.messages().length !== this.lastCount) {
      this.lastCount = this.copilot.messages().length;
      this.scrollDown();
    }
  }

  send(text: string): void {
    const q: string = text.trim();
    if (!q) return;
    this.copilot.ask(q);
    this.draft = '';
  }

  sections(r: CopilotResponse): Section[] {
    return [
      { title: 'Internal Data Analysis', icon: '📊', items: r.internalDataAnalysis ?? [] },
      { title: 'Market News & External Insights', icon: '🌐', items: r.marketNewsExternal ?? [] },
      { title: 'Data Quality Findings', icon: '🧹', items: r.dataQualityFindings ?? [] },
      { title: 'Enriched Data Observations', icon: '✨', items: r.enrichedDataObservations ?? [] },
      { title: 'Risks & Opportunities', icon: '⚖️', items: r.risksAndOpportunities ?? [] },
      { title: 'Recommended Actions', icon: '✅', items: r.recommendedActions ?? [] },
    ];
  }

  private scrollDown(): void {
    const el: HTMLDivElement | undefined = this.scroll?.nativeElement;
    if (el) {
      el.scrollTop = el.scrollHeight;
    }
  }
}
