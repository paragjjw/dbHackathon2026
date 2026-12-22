import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { NavigationEnd, Router, RouterModule } from '@angular/router';
import { filter } from 'rxjs';
import { CopilotService } from './core/copilot.service';
import { SseService } from './core/sse.service';
import { ThemeService } from './core/theme.service';
import { CopilotWidgetComponent } from './shared/copilot-widget.component';
import { ToastHostComponent } from './shared/toast-host.component';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, RouterModule, ToastHostComponent, CopilotWidgetComponent],
  template: `
    <header class="sticky top-0 z-30 border-b border-db-line bg-db-ink/80 backdrop-blur-md">
      <div class="max-w-7xl mx-auto px-6 h-14 flex items-center justify-between">
        <a routerLink="/watchlist" class="flex items-center gap-3">
          <span class="w-9 h-9 rounded-lg bg-db-red flex items-center justify-center font-extrabold text-white text-sm">dL</span>
          <div>
            <div class="font-extrabold text-white leading-none tracking-tight">db<span class="text-db-red">Lens</span></div>
            <div class="text-[10px] text-slate-400 leading-none mt-0.5">AI Counterparty &amp; Risk Intelligence</div>
          </div>
        </a>
        <nav class="flex items-center gap-2 text-sm">
          <a routerLink="/watchlist" routerLinkActive="!bg-white/10 !text-white"
             class="btn !border-transparent text-slate-300">Ops Watchlist</a>
          <a routerLink="/rm" routerLinkActive="!bg-white/10 !text-white"
             class="btn !border-transparent text-slate-300">RM Dashboard</a>
          <a routerLink="/cp/MER-4471" [queryParams]="{persona:'RM'}" routerLinkActive="!bg-white/10 !text-white"

                       class="btn !border-transparent text-slate-300">RM Report</a>
                    <span class="chip ml-2 !text-[10px] text-slate-400">Powered by Google Vertex AI</span>
                    <button class="btn !px-2.5 ml-1" (click)="theme.toggle()"
                            [attr.aria-label]="theme.mode() === 'dark' ? 'Switch to light theme' : 'Switch to dark theme'"
                            title="Toggle light / dark theme">
                      {{ theme.mode() === 'dark' ? '🌙' : '☀️' }}
                    </button>
                  </nav>
                </div>
              </header>

              <main class="pb-16"><router-outlet></router-outlet></main>
              <app-toast-host></app-toast-host>
              <app-copilot-widget></app-copilot-widget>

              <footer class="fixed bottom-0 inset-x-0 border-t border-db-line bg-db-ink/80 backdrop-blur px-6 py-2 text-[11px] text-slate-500 flex items-center justify-between">
                <span>dbLens · Powered by Google Vertex AI &amp; the 10-Factor Intelligence Engine · In-memory demo</span>
                <span class="flex items-center gap-1.5">
                  <span class="w-1.5 h-1.5 rounded-full" [style.background]="sse.connected() ? '#22c55e' : '#64748b'"></span>
                  {{ sse.connected() ? 'Live risk feed' : 'Feed idle' }}
                </span>
              </footer>
            `,
          })
          export class AppComponent {
            sse = inject(SseService);
            theme = inject(ThemeService);
            private copilot = inject(CopilotService);
            private router = inject(Router);

            constructor() {
              this.sse.connect();
              // Scope the Copilot to the counterparty currently being viewed.
              this.router.events
                .pipe(filter((e): e is NavigationEnd => e instanceof NavigationEnd))
                .subscribe((e) => {
                  const m = e.urlAfterRedirects.match(/\/cp\/([^/?#]+)/);
                  this.copilot.setContext(m ? decodeURIComponent(m[1]) : null);
                });
            }
          }
