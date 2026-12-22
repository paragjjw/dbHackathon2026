import { CommonModule } from '@angular/common';
import { Component, Input, OnChanges, inject, signal } from '@angular/core';
import { ApiService } from '../core/api.service';
import { RmBrief } from '../core/models';
import { healthColor, money, moneyExact } from '../core/ui.util';
import { GaugeComponent } from '../shared/gauge.component';

@Component({
  selector: 'app-rm-copilot',
  standalone: true,
  imports: [CommonModule, GaugeComponent],
  template: `
    @if (brief(); as b) {
      <div class="grid grid-cols-12 gap-4">
        <!-- header banner -->
        <div class="col-span-12 glass p-5 flex flex-wrap items-center justify-between gap-4">
          <div>
            <div class="label">RM Report</div>
            <div class="text-xl font-bold text-white flex items-center gap-3">
              {{ b.counterparty.legalName }}
              <span class="text-slate-400 text-sm font-normal">360° relationship brief</span>
            </div>
            <div class="text-xs text-slate-500 mt-1">RM: {{ b.counterparty.relationshipManager }} · {{ b.counterparty.domicile }} · {{ b.counterparty.type.replace('_',' ') | titlecase }}</div>
          </div>
        </div>

        <!-- left column -->
        <div class="col-span-12 lg:col-span-4 space-y-4">
          <div class="glass p-5">
            <span class="label">Relationship Health</span>
            <app-gauge [value]="b.riskScore.relationshipHealthScore" [color]="healthColor(b.riskScore.relationshipHealthScore)"
                       label="1–10 relationship health"></app-gauge>
            <div class="grid grid-cols-2 gap-3 mt-3 text-center">
              <div><div class="label">AUM</div><div class="text-white font-bold">{{ money(b.counterparty.aum) }}</div></div>
              <div><div class="label">Revenue</div><div class="text-white font-bold">{{ money(b.counterparty.annualRevenueToBank) }}</div></div>
                                                      </div>
                                                    </div>

                                                    @if (b.crossSellHighlight) {
                                                      <div class="glass p-5 border-emerald-500/30" style="box-shadow:0 0 0 1px rgba(16,185,129,.25)">
                                                        <div class="flex items-center gap-2 mb-1">
                                                          <span class="text-good text-lg">📈</span>
                                                          <span class="label text-good">Cross-sell signal</span>
                                                        </div>
                                                        <p class="text-sm text-white font-medium">{{ b.crossSellHighlight }}</p>
                                                        <div class="chip mt-3 !bg-emerald-500/10 !border-emerald-500/30 text-emerald-300">Prime-brokerage upsell opportunity</div>
                                                      </div>
                                                    }

                                                    <div class="glass p-5">
                                                      <div class="label mb-3">Urgent items</div>
                                                      <div class="space-y-2">
                                                        @for (u of b.urgentItems; track u) {
                                                          <div class="flex items-start gap-2 text-sm text-warn"><span>⚠</span>{{ u }}</div>
                                                        } @empty {
                                                          <div class="text-sm text-slate-500">No urgent items.</div>
                                                        }
                                                      </div>
                                                    </div>
                                                  </div>

                                                  <!-- right column -->
                                                  <div class="col-span-12 lg:col-span-8 space-y-4">
                                                    <div class="glass p-5">
                                                      <div class="flex items-center justify-between mb-2">
                                                        <span class="label">AI Relationship Brief</span>
                                                      </div>
                                                      <p class="text-sm text-slate-200 leading-relaxed whitespace-pre-line">{{ b.aiSummary }}</p>
                                                    </div>

                                                    <div class="glass p-5">
                                                      <div class="label mb-3">Recommended Next Best Actions</div>
                                                      <div class="flex flex-wrap gap-2">
                                                        @for (a of b.nextBestActions; track a; let i =$index) {
                                                                                                                      <div class="chip !py-2 !px-3 !text-sm hover:!border-db-red/50 hover:!bg-db-red/5 transition cursor-default">
                                                                                                                        <span class="text-db-red font-bold mr-1">{{ i + 1 }}</span>{{ a }}
                                                                                                                      </div>
                                                                                                                    }
                                                                                                                  </div>
                                                                                                                </div>

                                                                                                                <!-- Investments & Exposures (beyond FX hedges) -->
                                                                                                                <div class="glass p-5">
                                                                                                                  <div class="flex items-center justify-between mb-4">
                                                                                                                    <span class="label">Investments & Exposures</span>
                                                                                                                    <span class="chip">Total value {{ money(b.totalInvestmentValue) }}</span>
                                                                                                                  </div>

                                                                                                                  <div class="grid grid-cols-2 sm:grid-cols-4 gap-3 mb-4">
                                                                                                                    <div class="glass-2 p-3">
                                                                                                                      <div class="label">AUM</div>
                                                                                                                      <div class="text-white font-bold text-sm">{{ money(b.counterparty.aum) }}</div>
                                                                                                                    </div>
                                                                                                                    <div class="glass-2 p-3">
                                                                                                                      <div class="label">Annual revenue</div>
                                                                                                                      <div class="text-white font-bold text-sm">{{ money(b.counterparty.annualRevenueToBank) }}</div>
                                                                                                                    </div>
                                                                                                                    <div class="glass-2 p-3">
                                                                                                                      <div class="label">Gross claim exposure</div>
                                                                                                                      <div class="text-white font-bold text-sm">{{ money(b.grossClaimExposure) }}</div>
                                                                                                                    </div>
                                                                                                                    <div class="glass-2 p-3">
                                                                                                                      <div class="label">Credit risk exposure</div>
                                                                                                                      <div class="font-bold text-sm" [style.color]="b.riskScore.creditRiskExposure > 0 ? '#f97316' : '#22c55e'">
                                                                                                                        {{ b.riskScore.creditRiskExposure > 0 ? moneyExact(b.riskScore.creditRiskExposure) : '$0' }}
                                                                                                                      </div>
                                                                                                                    </div>
                                                                                                                  </div>

                                                                                                                  <div class="flex flex-wrap gap-1.5 m### b-4">
                                                                                                                                                                    @for (p of b.counterparty.products; track p) {
                                                                                                                                                                      <span class="chip !text-[11px]">{{ p }}</span>
                                                                                                                                                                    }
                                                                                                                                                                  </div>

                                                                                                                                                                  <div class="label mb-2">Holdings & positions</div>
                                                                                                                                                                  <div class="space-y-1.5 mb-4">
                                                                                                                                                                    @for (inv of b.investments; track inv.investmentId) {
                                                                                                                                                                      <div class="flex items-center justify-between text-sm py-1.5 border-b border-db-line/50">
                                                                                                                                                                        <div class="flex items-center gap-3">
                                                                                                                                                                          <span class="chip !text-[10px]">{{ inv.category }}</span>
                                                                                                                                                                          <span class="text-white font-medium">{{ inv.product }}</span>
                                                                                                                                                                        </div>
                                                                                                                                                                        <div class="flex items-center gap-4">
                                                                                                                                                                          <span class="text-slate-400 tabular-nums">{{ money(inv.notional) }}</span>
                                                                                                                                                                          <span class="tabular-nums font-semibold" [style.color]="inv.unrealizedPnl < 0 ? '#f97316' : '#22c55e'">
                                                                                                                                                                            {{ moneyExact(inv.unrealizedPnl) }}
                                                                                                                                                                          </span>
                                                                                                                                                                        </div>
                                                                                                                                                                      </div>
                                                                                                                                                                    } @empty {
                                                                                                                                                                      <div class="text-sm text-slate-500">No holdings recorded.</div>
                                                                                                                                                                    }
                                                                                                                                                                  </div>

                                                                                                                                                                  <div class="label mb-2">FX hedges</div>
                                                                                                                                                                  <div class="space-y-1.5">
                                                                                                                                                                    @for (h of b.hedges; track h.hedgeId) {
                                                                                                                                                                      <div class="flex items-center justify-between text-sm py-1 border-b border-db-line/50">
                                                                                                                                                                        <span class="text-white font-medium">{{ h.currencyPair }}</span>
                                                                                                                                                                        <span class="text-slate-400 tabular-nums">{{ money(h.notional) }}</span>
                                                                                                                                                                        <span class="tabular-nums" [style.color]="h.markToMarket < 0 ? '#f97316' : '#22c55e'">{{ moneyExact(h.markToMarket) }}</span>
                                                                                                                                                                                                                                                                                                                     <span class="text-slate-500 text-xs">exp {{ h.expiry }}</span>
                                                                                                                                                                                                                                                                                                                   </div>
                                                                                                                                                                                                                                                                                                                 } @empty {
                                                                                                                                                                                                                                                                                                                   <div class="text-sm text-slate-500">No FX hedges.</div>
                                                                                                                                                                                                                                                                                                                 }
                                                                                                                                                                                                                                                                                                               </div>
                                                                                                                                                                                                                                                                                                             </div>

                                                                                                                                                                                                                                                                                                             <div class="glass p-5">
                                                                                                                                                                                                                                                                                                               <div class="label mb-3">Recent CRM notes</div>
                                                                                                                                                                                                                                                                                                               <div class="space-y-2.5 max-h-56 overflow-auto pr-1">
                                                                                                                                                                                                                                                                                                                 @for (n of b.recentNotes; track n.noteId) {
                                                                                                                                                                                                                                                                                                                   <div class="text-sm border-l-2 pl-3" [style.borderColor]="sentimentColor(n.sentiment)">
                                                                                                                                                                                                                                                                                                                     <div class="text-slate-200">{{ n.text }}</div>
                                                                                                                                                                                                                                                                                                                     <div class="text-[11px] text-slate-500 mt-0.5">{{ n.author }} · {{ n.timestamp | slice:0:16 }}</div>
                                                                                                                                                                                                                                                                                                                   </div>
                                                                                                                                                                                                                                                                                                                 }
                                                                                                                                                                                                                                                                                                               </div>
                                                                                                                                                                                                                                                                                                             </div>
                                                                                                                                                                                                                                                                                                           </div>
                                                                                                                                                                                                                                                                                                         </div>
                                                                                                                                                                                                                                                                                                       } @else {
                                                                                                                                                                                                                                                                                                         <div class="glass p-10 text-center text-slate-500 animate-pulse">Loading RM brief…</div>
                                                                                                                                                                                                                                                                                                       }
                                                                                                                                                                                                                                                                                                     `,
                                                                                                                                                                                                                                                                                                   })
                                                                                                                                                                                                                                                                                                   export class RmCopilotComponent implements OnChanges {
                                                                                                                                                                                                                                                                                                     @Input({ required: true }) counterpartyId!: string;
                                                                                                                                                                                                                                                                                                     private api = inject(ApiService);

                                                                                                                                                                                                                                                                                                     brief = signal<RmBrief | null>(null);

                                                                                                                                                                                                                                                                                                     healthColor = healthColor;
                                                                                                                                                                                                                                                                                                     money = money;
                                                                                                                                                                                                                                                                                                     moneyExact = moneyExact;

                                                                                                                                                                                                                                                                                                     ngOnChanges(): void {
                                                                                                                                                                                                                                                                                                       if (this.counterpartyId) this.load();
                                                                                                                                                                                                                                                                                                     }

                                                                                                                                                                                                                                                                                                     load(): void {
                                                                                                                                                                                                                                                                                                       this.brief.set(null);
                                                                                                                                                                                                                                                                                                       this.api.rmBrief(this.counterpartyId).subscribe((b) => this.brief.set(b));
                                                                                                                                                                                                                                                                                                     }


                                                                                                                                                                                                                                                                                                     sentimentColor(s: string): string {
                                                                                                                                                                                                                                                                                                       return { POSITIVE: '#22c55e', NEUTRAL: '#64748b', NEGATIVE: '#ef4444' }[s] || '#64748b';
                                                                                                                                                                                                                                                                                                     }
                                                                                                                                                                                                                                                                                                   }
