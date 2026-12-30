import { ChatPanel } from './components/ChatPanel';
import { DashboardGrid } from './components/DashboardGrid';
import { useDashboardStream } from './hooks/useDashboardStream';

export function App() {
  const { panels, status, error, refresh } = useDashboardStream();

  return (
    <main className="app-layout">
      <DashboardGrid panels={panels} status={status} error={error} />
      <ChatPanel onPanelChanged={() => void refresh()} />
    </main>
  );
}
