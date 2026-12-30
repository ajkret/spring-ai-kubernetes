import type { StreamStatus } from '../hooks/useDashboardStream';
import type { DashboardPanel } from '../types';
import { PanelCard } from './PanelCard';

interface DashboardGridProps {
  panels: DashboardPanel[];
  status: StreamStatus;
  error: string | null;
}

export function DashboardGrid({ panels, status, error }: DashboardGridProps) {
  return (
    <section className="dashboard-pane" aria-label="Tracked Market Panels">
      <header className="pane-header">
        <div>
          <h1>Fin Radar</h1>
          <p className="pane-subtitle">
            Managed entirely by the AI Agent · Latest 10 snapshots updated every 10 minutes
          </p>
        </div>
        <span className={`stream-badge status-${status}`}>
          <span className="status-dot" />
          {status === 'connected'
            ? 'Live SSE'
            : status === 'connecting'
            ? 'Connecting...'
            : 'Reconnecting...'}
        </span>
      </header>

      {error && <div className="banner-error">{error}</div>}

      {panels.length === 0 ? (
        <div className="empty-state">
          <p>No panels tracked yet.</p>
          <p className="muted">
            Ask the agent on the right, e.g.{' '}
            <code>&quot;Add the BRL to USD conversion rate to the panel&quot;</code>
          </p>
        </div>
      ) : (
        <div className="panels-grid">
          {panels.map((panel) => (
            <PanelCard key={panel.id} panel={panel} />
          ))}
        </div>
      )}
    </section>
  );
}
