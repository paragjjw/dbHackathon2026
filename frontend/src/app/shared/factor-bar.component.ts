import { CommonModule } from '@angular/common';
import { Component, Input } from '@angular/core';
import { RiskFactor } from '../core/models';
import { scoreColor } from '../core/ui.util';

/** 10-factor explainability bars. */
@Component({
  selector: 'app-factor-bar',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="space-y-2.5">
      @for (f of factors; track f.name) {
        <div class="group">
          <div class="flex items-center justify-between text-xs mb-1">
            <span class="text-slate-200 font-medium">{{ f.name }}
              <span class="chip ml-1 !py-0 !px-1.5 !text-[10px] text-slate-400">{{ f.source }}</span>
            </span>
            <span class="tabular-nums text-slate-400">{{ f.score }} · w{{ f.weightPct }}</span>
          </div>
          <div class="h-2 rounded-full bg-white/5 overflow-hidden">
            <div class="h-full rounded-full" style="transition:width .8s ease"
                 [style.width.%]="f.score * 10" [style.background]="color(f.score)"></div>
          </div>
          <div class="text-[11px] text-slate-500 mt-0.5 opacity-0 group-hover:opacity-100 transition">{{ f.rationale }}</div>
        </div>
      }
    </div>
  `,
})
export class FactorBarComponent {
  @Input() factors: RiskFactor[] = [];
  @Input() invert = false;
  color(score: number): string {
    return this.invert ? scoreColor(10 - score) : scoreColor(score);
  }
}
