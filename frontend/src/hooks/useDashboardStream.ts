import { useCallback, useEffect, useState } from 'react';
import { fetchPanels } from '../api/client';
import type { DashboardPanel } from '../types';

export type StreamStatus = 'connecting' | 'connected' | 'disconnected';

export function useDashboardStream() {
  const [panels, setPanels] = useState<DashboardPanel[]>([]);
  const [status, setStatus] = useState<StreamStatus>('connecting');
  const [error, setError] = useState<string | null>(null);

  const refresh = useCallback(async () => {
    try {
      const data = await fetchPanels();
      setPanels(data);
      setError(null);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to reach backend');
    }
  }, []);

  useEffect(() => {
    refresh();

    const eventSource = new EventSource('/api/stream/dashboard');

    const handlePanelsEvent = (event: MessageEvent) => {
      try {
        const updated: DashboardPanel[] = JSON.parse(event.data);
        setPanels(updated);
        setStatus('connected');
        setError(null);
      } catch {
        // Ignore malformed payloads
      }
    };

    eventSource.onopen = () => {
      setStatus('connected');
      setError(null);
    };

    eventSource.addEventListener('dashboard-snapshot', handlePanelsEvent);
    eventSource.addEventListener('panel-added', handlePanelsEvent);
    eventSource.addEventListener('panel-removed', handlePanelsEvent);
    eventSource.addEventListener('panel-updated', handlePanelsEvent);

    eventSource.onerror = () => {
      setStatus('disconnected');
    };

    return () => {
      eventSource.close();
    };
  }, [refresh]);

  return { panels, status, error, refresh };
}
