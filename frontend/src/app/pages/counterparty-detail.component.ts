import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterModule } from '@angular/router';
import { Audience } from '../core/models';
import { ReportCardComponent } from './report-card.component';
import { RmCopilotComponent } from './rm-copilot.component';

@Component({
  selector: 'app-counterparty-detail',
  standalone: true,
  imports: [CommonModule, RouterModule, ReportCardComponent, RmCopilotComponent],
  template: `
    <div class="max-w-7xl mx-auto px-6 py-6">
      <div class="flex flex-wrap items-center justify-between gap-4 mb-5">
        <div class="flex items-center gap-3">
          <button class="btn !px-2.5" routerLink="/watchlist">←</button>
          <div>
            <h1 class="text-xl font-extrabold text-white">{{ id() }}</h1>
            <p class="text-xs text-slate-400">Same counterparty · one shared intelligence engine · two personas</p>
          </div>
        </div>

        <!-- persona switcher -->
        <div class="glass-2 p-1 flex items-center gap-1">
          <button class="px-4 py-2 rounded-lg text-sm font-semibold transition"
                  [class]="persona() === 'OPS' ? 'bg-db-red text-white shadow-glow' : 'text-slate-400 hover:text-white'"
                  (click)="setPersona('OPS')">
            🛡 Ops · Report Card
          </button>
          <button class="px-4 py-2 rounded-lg text-sm font-semibold transition"
                  [class]="persona() === 'RM' ? 'bg-db-red text-white shadow-glow' : 'text-slate-400 hover:text-white'"
                  (click)="setPersona('RM')">
            🤝 RM · Report
          </button>
        </div>
      </div>

      <div class="animate-pop" [class.hidden]="persona() !== 'OPS'"><app-report-card [counterpartyId]="id()"></app-report-card>
                                                                          </div>
                                                                          <div class="animate-pop" [class.hidden]="persona() !== 'RM'">
                                                                            <app-rm-copilot [counterpartyId]="id()"></app-rm-copilot>
                                                                          </div>
                                                                        </div>
                                                                      `,
                                                                    })
                                                                    export class CounterpartyDetailComponent implements OnInit {
                                                                      private route = inject(ActivatedRoute);
                                                                      private router = inject(Router);

                                                                      id = signal('');
                                                                      persona = signal<Audience>('OPS');

                                                                      ngOnInit(): void {
                                                                        this.route.paramMap.subscribe((p) => this.id.set(p.get('id') || ''));
                                                                        this.route.queryParamMap.subscribe((q) => {
                                                                          const persona = (q.get('persona') as Audience) || 'OPS';
                                                                          this.persona.set(persona === 'RM' ? 'RM' : 'OPS');
                                                                        });
                                                                      }

                                                                      setPersona(p: Audience): void {
                                                                        this.persona.set(p);
                                                                        this.router.navigate([], {
                                                                          queryParams: { persona: p },
                                                                          queryParamsHandling: 'merge',
                                                                          replaceUrl: true,
                                                                        });
                                                                      }
                                                                    }

