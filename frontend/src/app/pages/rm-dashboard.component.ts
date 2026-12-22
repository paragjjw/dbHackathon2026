import { CommonModule } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterModule } from '@angular/router';

import { ApiService } from '../core/api.service';
import { Meeting, TranscriptAnalysisResponse, WatchlistRow } from '../core/models';
import { ToastService } from '../core/toast.service';
import { money, scoreColor, trendGlyph } from '../core/ui.util';

interface ChecklistItem {
  text: string;
  checked: boolean;
}

@Component({
  selector: 'app-rm-dashboard',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterModule],
  template: `
    <div class="max-w-7xl mx-auto px-6 py-6">

      <!-- header -->

      <div class="flex flex-wrap items-center justify-between gap-4 mb-5">

        <div>
          <h1 class="text-2xl font-extrabold text-white">
            RM Dashboard
          </h1>

          <p class="text-sm text-slate-400 mt-1">
            Meetings management & counterparty book • Relationship Manager workspace
          </p>
        </div>

        <div class="flex items-center gap-2">
          <span class="label">Relationship Manager</span>
                <select
                  class="rounded-lg bg-black/30 border border-db-line px-3 py-2 text-sm text-white"
                  [ngModel]="rm()"
                  (ngModelChange)="switchRm($event)">

                  @for (m of managers(); track m) {
                    <option [value]="m">{{ m }}</option>
                  }

                </select>
              </div>

            </div>

                      <!-- ================= SECTION 1 - MEETINGS ================= -->

                      <div class="glass p-5 mb-5">

                        <div class="flex items-center justify-between mb-4">
                          <h2 class="text-lg font-bold text-white">Meetings</h2>

                          <button
                            class="btn-red"
                            (click)="openSchedule()">
                            + Schedule meeting
                          </button>
                        </div>

                        <!-- schedule form -->

                        @if (scheduling()) {

                          <div class="glass-2 p-4 mb-4">

                            <div class="label mb-2">
                              New upcoming meeting
                            </div>

                            <div class="grid grid-cols-1 sm:grid-cols-4 gap-2">

                              <select
                                class="rounded-lg bg-black/30 border border-db-line px-3 py-2 text-sm text-white sm:col-span-1"
                                [(ngModel)]="newCp">

                                @for (c of counterparties(); track c.counterpartyId) {
                                  <option [value]="c.counterpartyId">
                                    {{ c.name }}
                                  </option>
                                }

                                        </select>

                                        <input
                                          class="rounded-lg bg-black/30 border border-db-line px-3 py-2 text-sm text-white sm:col-span-2"
                                          [(ngModel)]="newTitle"
                                          placeholder="Meeting title" />

                                        <input
                                          type="datetime-local"
                                          class="rounded-lg bg-black/30 border border-db-line px-3 py-2 text-sm text-white"
                                          [(ngModel)]="newWhen" />

                                      </div>

                                      <div class="flex justify-end gap-2 mt-3">
                                        <button
                                          class="btn"
                                          (click)="scheduling.set(false)">
                                          Cancel
                                        </button>

                                        <button
                                          class="btn-red"
                                          [disabled]="!newCp || !newWhen"
                                          (click)="schedule()">
                                          Schedule
                                        </button>
                                      </div>

                                    </div>

                                  }

                                  <!-- upcoming -->

                                  <div class="label mb-2">
                                    Upcoming
                                  </div>

                                  <div class="space-y-2 mb-5">

                                    @for (m of upcoming(); track m.meetingId) {

                                      <div class="glass-2 px-4 py-3 flex flex-wrap items-center justify-between gap-3">

                                        <div>

                                          <div class="text-white font-semibold">
                                            {{ m.title }}
                                          </div>

                                          <div class="text-xs text-slate-500">
                                            {{ m.counterpartyName }} • {{ m.scheduledAt | slice:0:16 }}
                                          </div>

                                        </div>

                                        <span class="chip !bg-blue-500/10 !border-blue-500/30 text-blue-300">
                                          Upcoming
                                        </span>

                                      </div>

                                    } @empty {

                                      <div class="text-sm text-slate-500">
                                        No upcoming meetings.
                                      </div>

                                    }

                                  </div>

                                  <!-- past -->

                                  <div class="label mb-2">Past</div>

                                  <div class="space-y-2">

                                    @for (m of past(); track m.meetingId) {

                                      <div class="glass-2 px-4 py-3">

                                        <div class="flex flex-wrap items-center justify-between gap-3">

                                          <div>

                                            <div class="text-white font-semibold flex items-center gap-2">

                                              {{ m.title }}

                                              @if (m.outcomeLogged) {
                                                <span class="chip !text-[10px] text-good">
                                                  Outcome logged
                                                </span>
                                              }

                                            </div>

                                            <div class="text-xs text-slate-500">
                                              {{ m.counterpartyName }} • {{ m.scheduledAt | slice:0:16 }}
                                            </div>

                                            @if (m.outcomeSummary) {
                                              <div class="text-xs text-slate-400 mt-1">
                                                {{ m.outcomeSummary }}
                                              </div>
                                            }

                                          </div>

                                          <div class="flex items-center gap-2">

                                            <button
                                              class="btn !py-1.5 !px-2 !text-xs"
                                              (click)="toggle(m, 'transcript')">
                                              Upload transcript
                                            </button>

                                            <button
                                              class="btn-red !py-1.5 !px-2 !text-xs"
                                              (click)="toggle(m, 'outcome')">
                                              Log outcome
                                            </button>

                                          </div>

                                        </div>

                                        <!-- transcript AI panel -->

                                              @if (active()?.meetingId === m.meetingId && mode() === 'transcript') {

                                                <div class="mt-3 border-t border-db-line pt-3">

                                                  <div class="label mb-2">
                                                    Paste meeting transcript
                                                  </div>

                                                  <textarea
                                                    rows="5"
                                                    class="w-full rounded-lg bg-black/30 border border-db-line px-3 py-2 text-sm text-white"
                                                    [(ngModel)]="transcript"
                                                    placeholder="Paste the meeting transcript here.">
                                                  </textarea>

                                                  <div class="flex justify-end gap-2 mt-2">

                                                    <button
                                                      class="btn !text-xs"
                                                      (click)="close()">
                                                      Cancel
                                                    </button>

                                                    <button
                                                      class="btn-red !text-xs"
                                                      [disabled]="!transcript.trim() || analyzing()"
                                                      (click)="analyze(m)">

                                                      {{ analyzing() ? 'Analyzing...' : '✨ Analyze with AI' }}

                                                    </button>

                                                  </div>

                                                  @if (analysis(); as a) {

                                                              <div class="mt-3 space-y-3">

                                                                <div class="text-xs text-slate-400">
                                                                  AI extracted the following — review, edit and select what to log:
                                                                </div>

                                                                <ng-container
                                                                  [ngTemplateOutlet]="checklist"
                                                                  [ngTemplateOutletContext]="{
                                                                    title: 'Meeting outcomes',
                                                                    items: outcomes
                                                                  }">
                                                                </ng-container>

                                                                <ng-container
                                                                  [ngTemplateOutlet]="checklist"
                                                                  [ngTemplateOutletContext]="{
                                                                    title: 'Key discussion points',
                                                                    items: keyPoints
                                                                  }">
                                                                </ng-container>

                                                                <ng-container
                                                                  [ngTemplateOutlet]="checklist"
                                                                  [ngTemplateOutletContext]="{
                                                                    title: 'Action items',
                                                                    items: actions
                                                                  }">
                                                                </ng-container>

                                                                <ng-container
                                                                  [ngTemplateOutlet]="checklist"
                                                                  [ngTemplateOutletContext]="{
                                                                    title: 'Risks & concerns',
                                                                    items: risks
                                                                  }">
                                                                </ng-container>

                                                                <ng-container
                                                                  [ngTemplateOutlet]="checklist"
                                                                  [ngTemplateOutletContext]="{
                                                                    title: 'Follow-up recommendations',
                                                                    items: followUps
                                                                  }">
                                                                </ng-container>

                                                                <div class="flex justify-end">

                                                                  <button
                                                                    class="btn-red !text-xs"
                                                                    [disabled]="saving()"
                                                                    (click)="logFromTranscript(m)">

                                                                    {{ saving() ? 'Saving…' : 'Confirm & log selected' }}

                                                                  </button>

                                                                </div>

                                                              </div>

                                                            }

                                                          </div>

                                                        }

                                                    <!-- manual outcome panel -->

                                                    @if (active()?.meetingId === m.meetingId && mode() === 'outcome') {

                                                      <div class="mt-3 border-t border-db-line pt-3 space-y-2">

                                                        <input
                                                          class="w-full rounded-lg bg-black/30 border border-db-line px-3 py-2 text-sm text-white"
                                                          [(ngModel)]="oAction"
                                                          placeholder="Action taken (e.g. SSI fix scheduled)" />

                                                        <textarea
                                                          rows="2"
                                                          class="w-full rounded-lg bg-black/30 border border-db-line px-3 py-2 text-sm text-white"
                                                          [(ngModel)]="oSummary"
                                                          placeholder="Summary of what was agreed">
                                                        </textarea>

                                                        <div class="flex justify-end gap-2">

                                                          <button
                                                            class="btn !text-xs"
                                                            (click)="close()">
                                                            Cancel
                                                          </button>

                                                          <button
                                                            class="btn-red !text-xs"
                                                            [disabled]="!oAction.trim() || !oSummary.trim() || saving()"
                                                            (click)="logManual(m)">

                                                            {{ saving() ? 'Saving…' : 'Log outcome & update risk' }}

                                                          </button>

                                                        </div>

                                                      </div>

                                                    }

                                                    </div>

                                                    } @empty {

                                                      <div class="text-sm text-slate-500">
                                                        No past meetings.
                                                      </div>

                                                    }

                                                    </div>

                                                    </div>

                                                    <!-- ================= SECTION 2 - COUNTERPARTIES ================= -->

                                                    <div class="glass p-5">

                                                      <h2 class="text-lg font-bold text-white mb-4">
                                                        Counterparties managed by {{ rm() }}
                                                      </h2>

                                                      <div class="grid grid-cols-12 gap-2 px-2 py-2 text-[11px] uppercase tracking-wider text-slate-500 border-b border-db-line">

                                                        <div class="col-span-5">Counterparty</div>
                                                        <div class="col-span-2 text-center">Health</div>
                                                        <div class="col-span-2 text-center">Trend</div>
                                                        <div class="col-span-3 text-right">90d cost</div>

                                                      </div>

                                                      @for (c of counterparties(); track c.counterpartyId) {

                                                          <div
                                                            class="grid grid-cols-12 gap-2 px-2 py-2.5 items-center border-b border-db-line/60 hover:bg-white/5 transition cursor-pointer"
                                                            (click)="openRmReport(c)">

                                                            <div class="col-span-5">

                                                              <div class="text-white font-medium">
                                                                {{ c.name }}
                                                              </div>

                                                              <div class="text-xs text-slate-500">
                                                                {{ c.counterpartyId }} • {{ c.type.replace('_', ' ') | titlecase }}
                                                              </div>

                                                            </div>

                                                            <div class="col-span-2 flex justify-center">

                                                              <span
                                                                class="w-8 h-8 rounded-lg flex items-center justify-center font-bold text-white text-sm"
                                                                [style.background]="scoreColor(c.settlementRiskScore) + '22'"
                                                                [style.color]="scoreColor(c.settlementRiskScore)">

                                                                {{ c.settlementRiskScore }}

                                                              </span>

                                                            </div>

                                                            <div class="col-span-2 text-center">

                                                              <span
                                                                class="inline-flex items-center gap-1 rounded-full px-2 py-0.5 text-xs font-semibold"
                                                                [style.background]="trendGlyph(c.trend).bg"
                                                                [style.color]="trendGlyph(c.trend).color">

                                                                {{ trendGlyph(c.trend).icon }}
                                                                {{ trendGlyph(c.trend).label }}

                                                              </span>

                                                            </div>

                                                            <div class="col-span-3 text-right text-slate-300 tabular-nums">
                                                              {{ money(c.totalCost90d) }}
                                                            </div>

                                                          </div>

                                                        } @empty {

                                                          <div class="text-sm text-slate-500 py-4">
                                                            No counterparties for this RM.
                                                          </div>

                                                        }

                                                      </div>

                                                      </div>

                                                      <!-- reusable checklist template -->

                                                      <ng-template #checklist let-title="title" let-items="items">

                                                        @if (items.length) {

                                                          <div>

                                                            <div class="label mb-1">
                                                              {{ title }}
                                                            </div>

                                                            <div class="space-y-1">

                                                              @for (it of items; track $index) {

                                                                <div class="flex items-center gap-2">

                                                                  <input
                                                                    type="checkbox"
                                                                    [(ngModel)]="it.checked"
                                                                    class="accent-db-red" />

                                                                  <input
                                                                    class="flex-1 rounded-lg bg-black/30 border border-db-line px-2 py-1 text-sm text-white"
                                                                    [(ngModel)]="it.text" />

                                                                </div>

                                                              }

                                                            </div>

                                                          </div>

                                                        }

                                                      </ng-template>
                                                      `,
                                                    })
                                                      export class RmDashboardComponent implements OnInit {

                                                        private api = inject(ApiService);
                                                        private route = inject(ActivatedRoute);
                                                        private router = inject(Router);
                                                        private toast = inject(ToastService);

                                                        scoreColor = scoreColor;
                                                        trendGlyph = trendGlyph;
                                                        money = money;

                                                        rm = signal('');

                                                        managers = signal<string[]>([]);
                                                        meetings = signal<Meeting[]>([]);
                                                        counterparties = signal<WatchlistRow[]>([]);

                                                        upcoming = computed(() =>
                                                          this.meetings().filter((m) => m.status === 'UPCOMING')
                                                        );

                                                        past = computed(() =>
                                                          this.meetings().filter((m) => m.status === 'PAST')
                                                        );

                                                        // per-meeting panel state
                                                          active = signal<Meeting | null>(null);
                                                          mode = signal<'outcome' | 'transcript' | null>(null);
                                                          analyzing = signal(false);
                                                          saving = signal(false);

                                                          // schedule form
                                                          scheduling = signal(false);
                                                          newCp = '';
                                                          newTitle = '';
                                                          newWhen = '';

                                                          // transcript + checklists
                                                          transcript = '';
                                                          analysis = signal<TranscriptAnalysisResponse | null>(null);
                                                          outcomes: ChecklistItem[] = [];
                                                          keyPoints: ChecklistItem[] = [];
                                                          actions: ChecklistItem[] = [];
                                                          risks: ChecklistItem[] = [];
                                                          followUps: ChecklistItem[] = [];

                                                          // manual outcome form
                                                          oAction = '';
                                                          oSummary = '';

                                                          private preselectCp: string | null = null;

                                                          ngOnInit(): void {
                                                            this.route.queryParamMap.subscribe((q) => (this.preselectCp = q.get('cp')));
                                                            this.api.rmManagers().subscribe((m) => {
                                                              this.managers.set(m);
                                                              this.route.paramMap.subscribe((p) => {
                                                                const rm = p.get('rm') || m[0] || '';
                                                                this.rm.set(rm);
                                                                this.loadFor(rm);
                                                              });
                                                            });
                                                          }

                                                          switchRm(rm: string): void {
                                                            this.router.navigate(['/rm', rm]);
                                                          }

                                                          loadFor(rm: string): void {
                                                            if (!rm) return;
                                                            this.api.rmMeetings(rm).subscribe((m) => this.meetings.set(m));
                                                            this.api.rmCounterparties(rm).subscribe((c) => {
                                                              this.counterparties.set(c);
                                                              if (this.preselectCp && c.some((x) => x.counterpartyId === this.preselectCp)) {
                                                                this.newCp = this.preselectCp;
                                                              }
                                                            });
                                                          }

                                                          openSchedule(): void {
                                                            this.scheduling.set(true);
                                                            if (!this.newCp && this.counterparties().length)
                                                              this.newCp = this.counterparties()[0].counterpartyId;
                                                          }

                                                          schedule(): void {
                                                            this.api
                                                              .scheduleMeeting({
                                                                counterpartyId: this.newCp,
                                                                rmName: this.rm(),
                                                                title: this.newTitle,
                                                                scheduledAt: this.newWhen
                                                              })
                                                              .subscribe(() => {
                                                                this.toast.push(
                                                                  'Meeting scheduled',
                                                                  `${this.newTitle || 'Meeting'} added`,
                                                                  'green'
                                                                );
                                                                this.scheduling.set(false);
                                                                this.newTitle = '';
                                                                this.newWhen = '';
                                                                this.loadFor(this.rm());
                                                              });
                                                          }


                                                      toggle(m: Meeting, mode: 'outcome' | 'transcript'): void {
                                                        if (this.active()?.meetingId === m.meetingId && this.mode() === mode) {
                                                          this.close();
                                                          return;
                                                        }

                                                        this.active.set(m);
                                                        this.mode.set(mode);
                                                        this.analysis.set(null);
                                                        this.transcript = '';
                                                        this.oAction = '';
                                                        this.oSummary = '';
                                                      }

                                                      close(): void {
                                                        this.active.set(null);
                                                        this.mode.set(null);
                                                        this.analysis.set(null);
                                                      }

                                                  analyze(m: Meeting): void {
                                                    this.analyzing.set(true);
                                                    this.api.analyzeTranscript({ counterpartyId: m.counterpartyId, transcript: this.transcript }).subscribe({
                                                      next: (a) => {
                                                        this.analyzing.set(false);
                                                        this.analysis.set(a);
                                                        this.outcomes = a.meetingOutcomes.map((t) => ({ text: t, checked: true }));
                                                        this.keyPoints = a.keyDiscussionPoints.map((t) => ({ text: t, checked: false }));
                                                        this.actions = a.actionItems.map((t) => ({ text: t, checked: true }));
                                                        this.risks = a.risksAndConcerns.map((t: string) => ({ text: t, checked: false }));
                                                        this.followUps = a.followUpRecommendations.map((t) => ({ text: t, checked: false }));
                                                        this.oSummary = a.suggestedSummary;
                                                        this.oAction = a.suggestedActionTaken;
                                                      },
                                                      error: () => {
                                                        this.analyzing.set(false);
                                                        this.toast.push('Analysis failed', 'Please try again', 'red');
                                                      },
                                                    });
                                                  }

logFromTranscript(m: Meeting): void {
  const picked = [...this.outcomes, ...this.actions, ...this.followUps].filter((i) => i.checked).map((i) => i.text);
  const summary = this.oSummary || picked.slice(0, 2).join(' ');
  const action = this.oAction || this.actions.find((a) => a.checked)?.text || 'Follow up on discussion points';
  this.submitOutcome(m, action, summary);
}

logManual(m: Meeting): void {
  this.submitOutcome(m, this.oAction, this.oSummary);
}

private submitOutcome(m: Meeting, actionTaken: string, summary: string): void {
  this.saving.set(true);
  this.api
    .logMeetingOutcome(m.counterpartyId, { rmName: this.rm(), actionTaken, summary, meetingId: m.meetingId })
    .subscribe({
      next: (res) => {
        this.saving.set(false);
        this.close();
        this.toast.push(
          'Outcome logged — risk recomputed',
          `${m.counterpartyName}: settlement risk now ${res.updatedRiskScore.settlementRiskScore}/10`,
          'green',
        );
        this.loadFor(this.rm());
      },
      error: () => {
        this.saving.set(false);
        this.toast.push('Failed to log outcome', 'Please try again', 'red');
      },
    });
}

openRmReport(c: WatchlistRow): void {
  this.router.navigate(['/cp', c.counterpartyId], { queryParams: { persona: 'RM' } });
}
}
