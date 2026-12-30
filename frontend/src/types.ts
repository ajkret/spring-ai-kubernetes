export interface RatePoint {
  value: number;
  change24h: number | null;
  recordedAt: string;
}

export interface DashboardPanel {
  id: number;
  symbol: string;
  displayName: string;
  category: string;
  sourceApi: string;
  unit: string;
  latestValue: number | null;
  change24h: number | null;
  lastUpdatedAt: string | null;
  history: RatePoint[];
}

export interface ChatResponse {
  reply: string;
  sessionId: string;
  provider: string;
  stubMode: boolean;
  panelChanged: boolean;
  timestamp: string;
}

export interface ChatMessage {
  id: string;
  role: 'user' | 'assistant';
  content: string;
  timestamp: string;
  meta?: string;
}
