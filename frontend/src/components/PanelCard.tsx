import type { DashboardPanel } from '../types';
import { Sparkline } from './Sparkline';

interface PanelCardProps {
  panel: DashboardPanel;
}

function formatNumber(value: number | null): string {
  if (value === null || Number.isNaN(value)) {
    return '—';
  }
  return new Intl.NumberFormat('en-US', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 4,
  }).format(value);
}

function formatTime(iso: string | null): string {
  if (!iso) {
    return 'Awaiting poll';
  }
  return new Date(iso).toLocaleTimeString([], {
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
  });
}

export function PanelCard({ panel }: PanelCardProps) {
  const recentDescending = [...panel.history].reverse();

  return (
    <article className="panel-card">
      <header className="panel-card-header">
        <div>
          <span className="panel-symbol">{panel.symbol}</span>
          <h2 className="panel-title">{panel.displayName}</h2>
        </div>
        <span className="panel-source">{panel.sourceApi}</span>
      </header>

      <div className="panel-metric">
        <span className="panel-value">{formatNumber(panel.latestValue)}</span>
        <span className="panel-unit">{panel.unit}</span>
        {panel.change24h !== null && (
          <span
            className={`panel-delta ${
              panel.change24h >= 0 ? 'positive' : 'negative'
            }`}
          >
            {panel.change24h >= 0 ? '+' : ''}
            {panel.change24h.toFixed(2)}%
          </span>
        )}
      </div>

      <Sparkline points={panel.history} />

      <div className="panel-history">
        <div className="panel-history-header">
          <span>Latest {recentDescending.length}/10 readings</span>
          <span>Updated: {formatTime(panel.lastUpdatedAt)}</span>
        </div>

        {recentDescending.length === 0 ? (
          <p className="panel-empty-history">
            Waiting for MarketPollingWorker to store snapshots...
          </p>
        ) : (
          <ul className="panel-history-list">
            {recentDescending.map((point, index) => (
              <li key={`${point.recordedAt}-${index}`}>
                <span>{formatTime(point.recordedAt)}</span>
                <strong>
                  {formatNumber(point.value)} {panel.unit}
                </strong>
              </li>
            ))}
          </ul>
        )}
      </div>
    </article>
  );
}
