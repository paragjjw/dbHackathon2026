import { CommonModule } from '@angular/common';
import { Component, Input } from '@angular/core';

/** Tiny SVG bar sparkline for weekly fail counts (10-week horizon). */
@Component({
  selector: 'app-sparkline',
  standalone: true,
  imports: [CommonModule],
  template: `
    <svg [attr.width]="width" [attr.height]="height" [attr.viewBox]="'0 0 ' + width + ' ' + height">
      @for (v of data; track $index) {
        <rect
          [attr.x]="$index * (barW + gap)"
          [attr.y]="height - barHeight(v)"
          [attr.width]="barW"
          [attr.height]="barHeight(v)"
          [attr.rx]="1.5"
          [attr.fill]="v > 0 ? color : 'var(--chart-track)'"
        />
      }
    </svg>
  `,
})
export class SparklineComponent {
  @Input() data: number[] = [];
  @Input() color = '#f97316';
  @Input() width = 96;
  @Input() height = 26;
  gap = 2;

  get barW(): number {
    const n = Math.max(this.data.length, 1);
    return (this.width - this.gap * (n - 1)) / n;
  }

  private get max(): number {
    return Math.max(1, ...this.data);
  }

  barHeight(v: number): number {
    if (v <= 0) return 3;
    return Math.max(3, (v / this.max) * (this.height - 2));
  }
}
