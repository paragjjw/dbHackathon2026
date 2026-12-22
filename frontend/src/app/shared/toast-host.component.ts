import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { ToastService } from '../core/toast.service';

@Component({
selector: 'app-toast-host',
standalone: true,
imports: [CommonModule],
template: `
<div class="fixed top-4 right-4 z-50 space-y-2 w-80">
    @for (t of toast.toasts(); track t.id) {
        <div class="glass p-3 animate-slidein flex items-start gap-3"
            [style.borderColor]="edge(t.tone)">
            <span class="mt-0.5 text-lg" [style.color]="edge(t.tone)"></span>
            <div class="flex-1">
                <div class="text-sm font-semibold text-white">{{ t.title }}</div>
                @if (t.body) { <div class="text-xs text-slate-400 mt-0.5">{{ t.body }}</div> }
            </div>
            <button class="text-slate-500 hover: text-white text-xs" (click)="toast.dismiss(t.id)">x</button>
        </div>
    }
    </div>
    `,
})

export class ToastHostComponent {
    toast = inject(ToastService);
    edge(tone: string): string {
    const map: Record<string, string> = { red: '#e30613', green: '#22c55e', amber: '#eab308', slate: '#64748b' };
    return map[tone] || '#e30613';
    }
}
