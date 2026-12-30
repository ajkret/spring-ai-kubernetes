import type { ChatResponse, DashboardPanel } from '../types';

const API_BASE = '/api';

export async function fetchPanels(): Promise<DashboardPanel[]> {
  const response = await fetch(`${API_BASE}/dashboard/panels`);
  if (!response.ok) {
    throw new Error(`Failed to fetch panels (${response.status})`);
  }
  return response.json();
}

export async function sendChatMessage(
  message: string,
  sessionId: string
): Promise<ChatResponse> {
  const response = await fetch(`${API_BASE}/chat`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ message, sessionId }),
  });

  if (!response.ok) {
    throw new Error(`Chat request failed (${response.status})`);
  }
  return response.json();
}
