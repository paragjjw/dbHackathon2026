import { CommonModule } from '@angular/common';
import { Component, Input, OnChanges, inject, signal } from '@angular/core';
import { ApiService } from '../core/api.service';
import { ReportCard } from '../core/models';
import { money, moneyExact, scoreColor, tierColor, trendGlyph } from '../core/ui.util';
import { DonutComponent } from '../shared/donut.component';
import { FactorBarComponent } from '../shared/factor-bar.component';
import { GaugeComponent } from '../shared/gauge.component';
import { SparklineComponent } from '../shared/sparkline.component';

@Component({
  selector: 'app-report-card',
  standalone: true,
  imports: [CommonModule, GaugeComponent, DonutComponent, FactorBarComponent, SparklineComponent],
  template: `
    @if (card(); as c) {
      <div class="grid grid-cols-12 gap-4">
        <!-- left: score + stats -->
        <div class="col-span-12 lg:col-span-4 space-y-4">
          <div class="glass p-5">
            <div class="flex items-center justify-between">
              <span class="label">Settlement Risk</span>
              <span class="chip" [style.color]="tierColor(c.riskScore.riskTier)"
                    [style.borderColor]="tierColor(c.riskScore.riskTier) + '55'">{{ c.riskScore.riskTier }}</span>
            </div>
            <app-gauge [value]="c.riskScore.settlementRiskScore" [color]="scoreColor(c.riskScore.settlementRiskScore)"
                       label="1–10 settlement risk"></app-gauge>
            <div class="flex items-center justify-center gap-2 mt-1 text-sm font-semibold"
                 [style.color]="trendGlyph(c.riskScore.trend).color">
              {{ trendGlyph(c.riskScore.trend).icon }} {{ c.riskScore.trend | titlecase }}
            </div>
          </div>

          <div class="glass p-5 grid grid-cols-2 gap-4">
                                                                <div>
                                                                  <div class="label">90-day cost</div>
                                                                  <div class="stat text-db-red">{{ moneyExact(c.riskScore.totalCost90d) }}</div>
                                                                </div>
                                                                <div>
                                                                  <div class="label">Risk exposure</div>
                                                                  @if (c.riskScore.creditRiskExposure > 0) {
                                                                    <div class="stat text-db-red">{{ moneyExact(c.riskScore.creditRiskExposure) }}</div>
                                                                    <div class="text-[10px] text-slate-500">Counterparty owes us — credit risk</div>
                                                                  } @else {
                                                                    <div class="stat text-good">$0</div>
                                                                    <div class="text-[10px] text-slate-500">No credit risk · we owe the counterparty</div>
                                                                  }
                                                                </div>
                                                                <div>
                                                                  <div class="label">Root cause</div>
                                                                  <div class="text-white font-semibold text-sm mt-1">{{ c.riskScore.primaryRootCause }}</div>
                                                                </div>
                                                                <div>
                                                                  <div class="label">Fails (10w)</div>
                                                                  <app-sparkline class="mt-1 block" [data]="c.failSparkline"
                                                                                 [color]="scoreColor(c.riskScore.settlementRiskScore)"></app-sparkline>
                                                                </div>
                                                              </div>

                                                              <div class="glass p-5">
                                                                <div class="label mb-3">Root-cause breakdown</div>
                                                                <app-donut [data]="c.rootCauseBreakdown"></app-donut>
                                                              </div>
                                                            </div>

                                                            <!-- right: AI + factors + fails -->
                                                            <div class="col-span-12 lg:col-span-8 space-y-4">
                                                              <div class="glass p-5">
                                                                <div class="flex items-center justify-between mb-2">
                                                                  <span class="label">AI Ops Summary</span>
                                                                </div>
                                                                <p class="text-sm text-slate-200 leading-relaxed whitespace-pre-line">{{ c.aiSummary }}</p>
                                                                @if (c.anomalies.length) {
                                                                                       <div class="mt-3 space-y-1">
                                                                                         @for (a of c.anomalies; track a) {
                                                                                           <div class="text-xs text-warn flex items-start gap-2"><span>⚠</span>{{ a }}</div>
                                                                                         }
                                                                                       </div>
                                                                                     }
                                                                                   </div>

                                                                                   <div class="glass p-5">
                                                                                     <div class="flex items-center justify-between mb-4">
                                                                                       <span class="label">10-Factor explainability</span>
                                                                                       <span class="chip">{{ c.dataSourceCount }} data sources</span>
                                                                                     </div>
                                                                                     <app-factor-bar [factors]="c.riskScore.settlementFactors"></app-factor-bar>
                                                                                   </div>

                                                                                   <!-- Failed trades -->
                                                                                   <div class="glass p-5">
                                                                                     <div class="flex items-center justify-between mb-3">
                                                                                       <span class="label">Failed trades</span>
                                                                                       <span class="chip">{{ c.failedTrades.length }} total</span>
                                                                                     </div>
                                                                                     <div class="space-y-1.5">
                                                                                       @for (t of c.failedTrades.slice(0, 6); track t.tradeId) {
                                                                                         <div class="flex items-center justify-between text-sm py-1.5 border-b border-db-line/50">
                                                                                           <div class="flex items-center gap-3">
                                                                                             <span class="chip !text-[10px] !text-db-red">{{ (t.failReason || 'FAILED').replace('_',' ') }}</span>
                                                                                             <span class="text-slate-400">{{ t.tradeId }}</span>
                                                                                             <span class="text-slate-500 text-xs">{{ t.instrument }} · {{ t.valueDate }}</span>
                                                                                           </div>
                                                                                           <span class="text-slate-300 tabular-nums">{{ money(t.notional) }}</span>
                                                                                         </div>
                                                                                       } @empty {
                                                                                         <div class="text-sm text-slate-500">No failed trades.</div>
                                                                                       }
                                                                                     </div>
                                                                                   </div><!-- Claims -->
                                                                                                   <div class="glass p-5">
                                                                                                     <div class="flex items-center justify-between mb-3">
                                                                                                       <span class="label">Claims</span>
                                                                                                       <span class="chip">{{ c.claims.length }} total</span>
                                                                                                     </div>
                                                                                                     <div class="space-y-1.5">
                                                                                                       @for (cl of c.claims; track cl.claimId) {
                                                                                                         <div class="flex items-center justify-between text-sm py-1.5 border-b border-db-line/50">
                                                                                                           <div class="flex items-center gap-3">
                                                                                                             <span class="chip !text-[10px]"
                                                                                                                   [class.text-good]="cl.direction === 'RECEIVABLE'"
                                                                                                                   [class.text-warn]="cl.direction === 'PAYABLE'">
                                                                                                               {{ cl.direction === 'RECEIVABLE' ? 'They owe us' : 'We owe them' }}
                                                                                                             </span>
                                                                                                             <span class="text-slate-400">{{ cl.description }}</span>
                                                                                                             <span class="text-slate-500 text-xs">{{ cl.raisedDate }} · {{ cl.status }}</span>
                                                                                                           </div>
                                                                                                           <span class="tabular-nums font-semibold"
                                                                                                                 [style.color]="cl.direction === 'RECEIVABLE' ? '#22c55e' : '#f97316'">{{ moneyExact(cl.amount) }}</span>
                                                                                                         </div>
                                                                                                       } @empty {
                                                                                                         <div class="text-sm text-slate-500">No open claims.</div>
                                                                                                       }
                                                                                                     </div>
                                                                                                   </div>

                                                                                                   <!-- Penalties -->
                                                                                                   <div class="glass p-5">
                                                                                                     <div class="flex items-center justify-between mb-3">
                                                                                                       <span class="label">Settlement penalties</span>
                                                                                                       <span class="chip text-db-red">{{ moneyExact(totalPenalties(c)) }} · 90d</span>
                                                                                                     </div>
                                                                                                     <div class="space-y-1.5">
                                                                                                       @for (f of c.recentFails.slice(0, 6); track f.failId) {
                                                                                                                                                                    <div class="flex items-center justify-between text-sm py-1.5 border-b border-db-line/50">
                                                                                                                                                                      <div class="flex items-center gap-3">
                                                                                                                                                                        <span class="chip !text-[10px]" [class.!text-db-red]="f.reason === 'SSI_MISMATCH'">{{ f.reason.replace('_',' ') }}</span>
                                                                                                                                                                        <span class="text-slate-400">{{ f.tradeId }}</span>
                                                                                                                                                                        <span class="text-slate-500 text-xs">{{ f.failDate }}</span>
                                                                                                                                                                      </div>
                                                                                                                                                                      <div class="flex items-center gap-4">
                                                                                                                                                                        <span class="text-slate-400 tabular-nums">{{ money(f.notional) }}</span>
                                                                                                                                                                        <span class="text-db-red tabular-nums font-semibold">{{ moneyExact(f.penaltyCost) }}</span>
                                                                                                                                                                      </div>
                                                                                                                                                                    </div>
                                                                                                                                                                  } @empty {
                                                                                                                                                                    <div class="text-sm text-slate-500">No settlement penalties.</div>
                                                                                                                                                                  }
                                                                                                                                                                </div>
                                                                                                                                                              </div>
                                                                                                                                                            </div>
                                                                                                                                                          </div>
                                                                                                                                                        } @else {
                                                                                                                                                          <div class="glass p-10 text-center text-slate-500 animate-pulse">Loading report card…</div>
                                                                                                                                                        }
                                                                                                                                                      `,
                                                                                                                                                    })
                                                                                                                                                    export class ReportCardComponent implements OnChanges {
                                                                                                                                                      @Input({ required: true }) counterpartyId!: string;
                                                                                                                                                      private api = inject(ApiService);

                                                                                                                                                      card = signal<ReportCard | null>(null);

                                                                                                                                                      scoreColor = scoreColor;
                                                                                                                                                      tierColor = tierColor;
                                                                                                                                                      trendGlyph = trendGlyph;
                                                                                                                                                      money = money;
                                                                                                                                                      moneyExact = moneyExact;

                                                                                                                                                      ngOnChanges(): void {
                                                                                                                                                        if (this.counterpartyId) this.load();
                                                                                                                                                      }

                                                                                                                                                      load(): void {
                                                                                                                                                        this.card.set(null);
                                                                                                                                                        this.api.reportCard(this.counterpartyId).subscribe((c) => this.card.set(c));
                                                                                                                                                      }

                                                                                                                                                      totalPenalties(c: ReportCard): number {
                                                                                                                                                        return c.recentFails.reduce((sum, f) => sum + f.penaltyCost, 0);
                                                                                                                                                      }
                                                                                                                                                    }


