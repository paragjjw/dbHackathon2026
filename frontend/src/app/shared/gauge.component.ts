import { CommonModule } from "@angular/common";
import { Component, Input, computed, signal } from "@angular/core";

/** Animated 1-10 SVG arc gauge. */
@Component({
  selector: "app-gauge",
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="flex flex-col items-center justify-center">
      <svg [attr.width]="size" [attr.height]="size * 0.62" viewBox="0 0 120 74">
        <path
          d="M10 68 A54 54 0 0 1 110 68"
          fill="none"
          stroke="var(--chart-track)"
          stroke-width="12"
          stroke-linecap="round"
          pathLength="100"
        />
        <path
          d="M10 68 A54 54 0 0 1 110 68"
          fill="none"
          [attr.stroke]="color"
          stroke-width="12"
          stroke-linecap="round"
          pathLength="100"
          style="transition: stroke-dashoffset .8s cubic-bezier(.22,1,.36,1), stroke .4s ease;"
          stroke-dasharray="100"
          [attr.stroke-dashoffset]="dashOffset()"
        />
        <text
          x="60"
          y="58"
          text-anchor="middle"
          class="fill-white"
          style="font-size:26px;font-weight:800"
        >
          {{ value }}
        </text>
        <text x="60" y="70" text-anchor="middle" fill="var(--chart-muted)" style="font-size:9px">
          / {{ max }}
        </text>
      </svg>
      <div class="label mt-1">{{ label }}</div>
    </div>
  `,
})
export class GaugeComponent {
  @Input() value = 0;
  @Input() max = 10;
  @Input() label = "";
  @Input() color = "#1e6ef2";
  @Input() size = 150;

  private ready = signal(false);
  constructor() {
    setTimeout(() => this.ready.set(true), 30);
  }

  // Fraction of the arc to fill (0..1), proportional to value/max
  fraction = computed(() => Math.max(0, Math.min(1, this.value / this.max)));

  // With pathLength=100 the dash units are percentages, so the fill is exactly proportional
  dashOffset = computed(() => (this.ready() ? 100 * (1 - this.fraction()) : 100));

  arcPath(): string {
    return "M10 68 A54 54 0 0 1 110 68";
  }
}
