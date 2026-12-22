import { RiskTier, Trend } from './models';

export function tierColor(tier: RiskTier): string {
  return {
    LOW: '#22c55e',
    MEDIUM: '#eab308',
    HIGH: '#f97316',
    CRITICAL: '#ef4444',
  }[tier];
}

export function scoreColor(score: number): string {
  if (score <= 3) return '#22c55e';
  if (score <= 5) return '#eab308';
  if (score <= 7) return '#f97316';
  return '#ef4444';
}

export function healthColor(score: number): string {
  if (score >= 8) return '#22c55e';
  if (score >= 6) return '#84cc16';
  if (score >= 4) return '#eab308';
  return '#ef4444';
}

export function trendGlyph(trend: Trend): { icon: string; color: string; label: string; bg: string } {
  switch (trend) {
    case 'WORSENING':
      return { icon: '⬆', color: '#ef4444', label: 'Worsening', bg: 'rgba(239,68,68,.12)' };
    case 'IMPROVING':
      return { icon: '⬇', color: '#22c55e', label: 'Improving', bg: 'rgba(34,197,94,.12)' };
    default:
      return { icon: '➡', color: '#94a3b8', label: 'Stable', bg: 'rgba(148,163,184,.12)' };
  }
}

export function money(n: number): string {
  const abs = Math.abs(n);
  const sign = n < 0 ? '-' : '';
  if (abs >= 1_000_000_000) return `${sign}$${(abs / 1_000_000_000).toFixed(1)}B`;
  if (abs >= 1_000_000) return `${sign}$${(abs / 1_000_000).toFixed(1)}M`;
  if (abs >= 1_000) return `${sign}$${(abs / 1_000).toFixed(1)}K`;
  return `${sign}$${abs.toFixed(0)}`;
}

export function moneyExact(n: number): string {
  return (n < 0 ? '-' : '') + '$' + Math.abs(n).toLocaleString('en-US');
}
