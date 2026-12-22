import { CommonModule } from '@angular/common';
import { Component, Input, computed, signal } from '@angular/core';

interface Slice { label: string; value: number; color: string; offset: number; len: number; }

/** SVG donut for the root-cause breakdown. */
@Component({
  selector: 'app-donut',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="flex items-center gap-5">
      <svg width="132" height="132" viewBox="0 0 42 42">
        <circle cx="21" cy="21" r="15.915" fill="transparent" stroke="var(--chart-track)" stroke-width="6" />
        @for (s of slices(); track s.label) {
          <circle
            cx="21" cy="21" r="15.915" fill="transparent"
            [attr.stroke]="s.color" stroke-width="6"
            [attr.stroke-dasharray]="s.len + ' ' + (100 - s.len)"
            [attr.stroke-dashoffset]="25 - s.offset"
            style="transition: stroke-dasharray .7s ease;"
          />
        }
        <text x="21" y="20.5" text-anchor="middle" class="fill-white" style="font-size:7px;font-weight:800">{{ total() }}</text>
        <text x="21" y="26" text-anchor="middle" fill="var(--chart-muted)" style="font-size:3px">FAILS 90D</text>
      </svg>
      <div class="space-y-1.5">
        @for (s of slices(); track s.label) {
          <div class="flex items-center gap-2 text-xs">
            <span class="inline-block w-2.5 h-2.5 rounded-sm" [style.background]="s.color"></span>
            <span class="text-slate-300">{{ s.label }}</span>
            <span class="text-slate-500 tabular-nums">{{ s.value }}</span>
          </div>
        }
      </div>
    </div>
  `,
})
export class DonutComponent {
  private _data = signal<Record<string, number>>({});
  @Input() set data(v: Record<string, number>) { this._data.set(v || {}); }

  private palette = ['#e30613', '#f97316', '#eab308', '#3b82f6', '#8b5cf6', '#14b8a6'];

             total = computed(() => Object.values(this._data()).reduce((a, b) => a + b, 0));

             slices = computed<Slice[]>(() => {
               const entries = Object.entries(this._data()).sort((a, b) => b[1] - a[1]);
               const total = this.total() || 1;
               let offset = 0;
               return entries.map(([label, value], i) => {
                 const len = (value / total) * 100;
                 const slice = { label, value, color: this.palette[i % this.palette.length], offset, len };
                 offset += len;
                 return slice;
               });
             });
           }
