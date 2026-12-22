import { CommonModule } from '@angular/common';
import { Component, OnInit, effect, inject, signal } from '@angular/core';
import { Router, RouterModule } from '@angular/router';
import { ApiService } from '../core/api.service';
import { WatchlistRow } from '../core/models';
import { SseService } from '../core/sse.service';
import { ToastService } from '../core/toast.service';
import { money, moneyExact, scoreColor, tierColor, trendGlyph } from '../core/ui.util';
import { SparklineComponent } from '../shared/sparkline.component';

@Component({
  selector: 'app-ops-dashboard',
  standalone: true,
  imports: [CommonModule, RouterModule, SparklineComponent],
  template: `
    <div class="max-w-7xl mx-auto px-6 py-6">
      <!-- header -->
      <div class="flex flex-wrap items-center justify-between gap-4 mb-5">
        <div>
          <h1 class="text-2xl font-extrabold text-white flex items-center gap-3">
            Counterparty Watchlist
            <span class="chip !border-db-red/40 !bg-db-red/10 text-db-red">10-day early warning</span>
          </h1>
          <p class="text-sm text-slate-400 mt-1">Powered by the 10-Factor Intelligence Engine · Ops / Settlement · all counterparties, highest risk first</p>
        </div>
        <div class="flex items-center gap-3">
          <span class="chip">
            <span class="w-2 h-2 rounded-full" [style.background]="sse.connected() ? '#22c55e' : '#64748b'"></span>
            {{ sse.connected() ? 'Live feed connected' : 'Connecting…' }}
          </span>
          <button class="btn-red" (click)="simulate()">⚡ Simulate live fail</button>
        </div>
      </div>

      <!-- 10 data sources badge -->
      <div class="glass-2 px-4 py-2.5 mb-4 flex flex-wrap items-center gap-2">
        <span class="label mr-1">10 data sources</span>
                                            @for (s of sources; track s) { <span class="chip">{{ s }}</span> }
                                          </div>

                                          <!-- table -->
                                          <div class="glass overflow-hidden">
                                            <div class="grid grid-cols-12 gap-2 px-4 py-3 text-[11px] uppercase tracking-wider text-slate-500 border-b border-db-line">
                                              <div class="col-span-1">#</div>
                                              <div class="col-span-3">Counterparty</div>
                                              <div class="col-span-1 text-center">Counterparty Health</div>
                                              <div class="col-span-1 text-center">Trend</div>
                                              <div class="col-span-2">Fails (10w)</div>
                                              <div class="col-span-1 text-right">90d cost</div>
                                              <div class="col-span-3 text-right">Actions</div>
                                            </div>

                                            @if (loading()) {
                                              @for (i of [1,2,3,4,5]; track i) {
                                                <div class="px-4 py-4 border-b border-db-line/60 animate-pulse">
                                                  <div class="h-4 bg-white/5 rounded w-2/3"></div>
                                                </div>
                                              }
                                            } @else {
                                              @for (r of rows(); track r.counterpartyId) {
                                                <div class="grid grid-cols-12 gap-2 px-4 py-3 items-center border-b border-db-line/60 hover:bg-white/5 transition cursor-pointer"
                                                     [class.animate-pop]="r.counterpartyId === flashed()"
                                                     (click)="openOps(r)">
                                                  <div class="col-span-1 text-slate-500 font-bold">{{ r.rank }}</div>

                                                  <div class="col-span-3">
                                                    <div class="font-semibold text-white flex items-center gap-2">
                                                      {{ r.name }}
                                                      @if (r.resolutionStatus === 'IN_PROGRESS') { <span class="chip !bg-amber-500/10 text-amber-400 !border-amber-500/30">IN PROGRESS</span> }
                                                    </div>
                                                    <div class="text-xs text-slate-500">{{ r.counterpartyId }} · {{ r.type.replace('_',' ') | titlecase }} · {{ r.primaryRootCause }}</div>
                                                                                                                                                            </div>

                                                                                                                                                            <div class="col-span-1 flex justify-center">
                                                                                                                                                              <span class="w-9 h-9 rounded-lg flex items-center justify-center font-bold text-white"
                                                                                                                                                                    [style.background]="scoreColor(r.settlementRiskScore) + '22'"
                                                                                                                                                                    [style.color]="scoreColor(r.settlementRiskScore)"
                                                                                                                                                                    [style.border]="'1px solid ' + scoreColor(r.settlementRiskScore) + '55'">
                                                                                                                                                                {{ r.settlementRiskScore }}
                                                                                                                                                              </span>
                                                                                                                                                            </div>

                                                                                                                                                            <div class="col-span-1 text-center">
                                                                                                                                                              <span class="inline-flex items-center gap-1.5 rounded-full px-2.5 py-1 text-xs font-semibold"
                                                                                                                                                                    [style.background]="trendGlyph(r.trend).bg" [style.color]="trendGlyph(r.trend).color">
                                                                                                                                                                <span class="text-sm leading-none">{{ trendGlyph(r.trend).icon }}</span>
                                                                                                                                                                {{ trendGlyph(r.trend).label }}
                                                                                                                                                              </span>
                                                                                                                                                            </div>

                                                                                                                                                            <div class="col-span-2"><app-sparkline [data]="r.failSparkline" [color]="scoreColor(r.settlementRiskScore)"></app-sparkline></div>

                                                                                                                                                            <div class="col-span-1 text-right">
                                                                                                                                                              <div class="font-semibold text-white tabular-nums">{{ money(r.totalCost90d) }}</div>
                                                                                                                                                              @if (r.riskScore.creditRiskExposure > 0) {
                                                                                                                                                                <div class="text-[10px] tabular-nums text-db-red">{{ moneyExact(r.riskScore.creditRiskExposure) }} at risk</div>
                                                                                                                                                              } @else {
                                                                                                                                                                <div class="text-[10px] tabular-nums text-good">No exposure</div>
                                                                                                                                                              }
                                                                                                                                                            </div>

                                                                                                                                                            <div class="col-span-3 flex justify-end gap-1.5" (click)="$event.stopPropagation()">
                                                                                                                                                              <button class="btn !py-1.5 !px-2 !text-xs" (click)="openOps(r)">Report Card</button>
                                                                                                                                                                                              <button class="btn !py-1.5 !px-2 !text-xs" (click)="openRm(r)">Flag to RM</button>
                                                                                                                                                                                              <button class="btn !py-1.5 !px-2 !text-xs" (click)="ticket(r)">Ticket</button>
                                                                                                                                                                                            </div>
                                                                                                                                                                                          </div>
                                                                                                                                                                                        }
                                                                                                                                                                                      }
                                                                                                                                                                                    </div>
                                                                                                                                                                                  </div>
                                                                                                                                                                                `,
                                                                                                                                                                              })
                                                                                                                                                                              export class OpsDashboardComponent implements OnInit {
                                                                                                                                                                                private api = inject(ApiService);
                                                                                                                                                                                sse = inject(SseService);
                                                                                                                                                                                private toast = inject(ToastService);
                                                                                                                                                                                private router = inject(Router);

                                                                                                                                                                                rows = signal<WatchlistRow[]>([]);
                                                                                                                                                                                loading = signal(true);
                                                                                                                                                                                flashed = signal<string | null>(null);

                                                                                                                                                                                sources = ['Trades', 'Settlements', 'Penalties', 'Claims', 'CRM', 'KYC', 'Payments', 'News', 'FX Hedges', 'Sanctions'];

                                                                                                                                                                                scoreColor = scoreColor;
                                                                                                                                                                                tierColor = tierColor;
                                                                                                                                                                                trendGlyph = trendGlyph;
                                                                                                                                                                                money = money;
                                                                                                                                                                                moneyExact = moneyExact;

                                                                                                                                                                                constructor() {
                                                                                                                                                                                  effect(() => {
                                                                                                                                                                                    const e = this.sse.lastEvent();
                                                                                                                                                                                    if (!e) return;
                                                                                                                                                                                    if (e.type === 'new-fail') {
                                                                                                                                                                                      this.toast.push('⚡ New settlement fail', e.plainEnglish, 'red');
                                                                                                                                                                                      this.flash(e.counterpartyId);
                                                                                                                                                                                      this.refresh();
                                                                                                                                                                                    } else if (e.type === 'risk-updated') {
                                                                                                                                                                                      this.toast.push('Risk recomputed', `${e.counterpartyId} → settlement ${e.settlementRiskScore}/10`, 'amber');
                                                                                                                                                                                      this.refresh();
                                                                                                                                                                                    }
                                                                                                                                                                                  });
                                                                                                                                                                                }

                                                                                                                                                                                ngOnInit(): void {
                                                                                                                                                                                  this.sse.connect();
                                                                                                                                                                                  this.refresh();
                                                                                                                                                                                }

                                                                                                                                                                                refresh(): void {
                                                                                                                                                                                  this.api.allWatchlist().subscribe({
                                                                                                                                                                                    next: (r) => {
                                                                                                                                                                                      this.rows.set(r);
                                                                                                                                                                                      this.loading.set(false);
                                                                                                                                                                                    },
                                                                                                                                                                                    error: () => this.loading.set(false),
                                                                                                                                                                                  });
                                                                                                                                                                                }

                                                                                                                                                                                flash(id?: string): void {
                                                                                                                                                                                  if (!id) return;
                                                                                                                                                                                  this.flashed.set(id);
                                                                                                                                                                                  setTimeout(() => this.flashed.set(null), 1200);
                                                                                                                                                                                }

                                                                                                                                                                                simulate(): void {
                                                                                                                                                                                          this.api.simulateFail('MER-4471').subscribe();
                                                                                                                                                                                        }

                                                                                                                                                                                        openOps(r: WatchlistRow): void {
                                                                                                                                                                                          this.router.navigate(['/cp', r.counterpartyId], { queryParams: { persona: 'OPS' } });
                                                                                                                                                                                        }
                                                                                                                                                                                        openRm(r: WatchlistRow): void {
                                                                                                                                                                                          // Flag to RM -> the relevant Relationship Manager's details page (RM dashboard),
                                                                                                                                                                                          // preselecting this counterparty.
                                                                                                                                                                                          this.router.navigate(['/rm', r.relationshipManager], { queryParams: { cp: r.counterpartyId } });
                                                                                                                                                                                        }
                                                                                                                                                                                        ticket(r: WatchlistRow): void {
                                                                                                                                                                                          this.toast.push('Ticket created', `INC-${Math.floor(Math.random() * 9000 + 1000)} raised for ${r.name}`, 'slate');
                                                                                                                                                                                        }
                                                                                                                                                                                      }
