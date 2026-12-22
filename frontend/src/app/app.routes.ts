import { Routes } from '@angular/router';
import { CounterpartyDetailComponent } from './pages/counterparty-detail.component';
import { OpsDashboardComponent } from './pages/ops-dashboard.component';
import { RmDashboardComponent } from './pages/rm-dashboard.component';

export const routes: Routes = [
  { path: '', redirectTo: 'watchlist', pathMatch: 'full' },
  { path: 'watchlist', component: OpsDashboardComponent },
  { path: 'cp/:id', component: CounterpartyDetailComponent },
  { path: 'rm', component: RmDashboardComponent },
  { path: 'rm/:rm', component: RmDashboardComponent },
  { path: '**', redirectTo: 'watchlist' },
];
