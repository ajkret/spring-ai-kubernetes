import { FormEvent, useEffect, useRef, useState } from 'react';
import { sendChatMessage } from '../api/client';
import type { ChatMessage } from '../types';

interface ChatPanelProps {
  onPanelChanged: () => void;
}

const VALIDATION_PROMPTS = [
  'What is the current IPCA index',
  'What is the current SELIC rate',
  'Add the BRL to USD conversion rate to the panel',
];

function generateId(): string {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID();
  }
  if (typeof crypto !== 'undefined' && typeof crypto.getRandomValues === 'function') {
    const bytes = new Uint8Array(16);
    crypto.getRandomValues(bytes);
    bytes[6] = (bytes[6] & 0x0f) | 0x40;
    bytes[8] = (bytes[8] & 0x3f) | 0x80;
    const hex = Array.from(bytes, (b) => b.toString(16).padStart(2, '0')).join('');
    return `${hex.slice(0, 8)}-${hex.slice(8, 12)}-${hex.slice(12, 16)}-${hex.slice(16, 20)}-${hex.slice(20)}`;
  }
  return `${Date.now()}-${Math.random().toString(16).slice(2)}`;
}

export function ChatPanel({ onPanelChanged }: ChatPanelProps) {
  const [sessionId] = useState(() => generateId());
  const [messages, setMessages] = useState<ChatMessage[]>([
    {
      id: 'welcome',
      role: 'assistant',
      content:
        'Hi! Ask me about Brazilian indexes (SELIC, IPCA, CDI), currency conversions, crypto prices, CNPJ lookups, or tell me which rates to add or remove from your dashboard.',
      timestamp: new Date().toISOString(),
    },
  ]);
  const [input, setInput] = useState('');
  const [sending, setSending] = useState(false);
  const bottomRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages]);

  async function submitPrompt(promptText: string) {
    const trimmed = promptText.trim();
    if (!trimmed || sending) {
      return;
    }

    const userMsg: ChatMessage = {
      id: generateId(),
      role: 'user',
      content: trimmed,
      timestamp: new Date().toISOString(),
    };

    setMessages((prev) => [...prev, userMsg]);
    setInput('');
    setSending(true);

    try {
      const res = await sendChatMessage(trimmed, sessionId);
      const assistantMsg: ChatMessage = {
        id: generateId(),
        role: 'assistant',
        content: res.reply,
        timestamp: res.timestamp,
        meta: `${res.provider}${res.stubMode ? ' · stub' : ''}`,
      };
      setMessages((prev) => [...prev, assistantMsg]);

      if (res.panelChanged) {
        onPanelChanged();
      }
    } catch (err) {
      setMessages((prev) => [
        ...prev,
        {
          id: generateId(),
          role: 'assistant',
          content:
            err instanceof Error
              ? `Error contacting backend: ${err.message}`
              : 'Unexpected error contacting backend.',
          timestamp: new Date().toISOString(),
          meta: 'error',
        },
      ]);
    } finally {
      setSending(false);
    }
  }

  function handleSubmit(event: FormEvent) {
    event.preventDefault();
    void submitPrompt(input);
  }

  return (
    <aside className="chat-pane" aria-label="AI Agent Chat">
      <header className="pane-header">
        <div>
          <h2>Agent Chat</h2>
          <p className="pane-subtitle">Spring AI · Ollama / Gemini / Claude</p>
        </div>
      </header>

      <div className="chat-messages">
        {messages.map((msg) => (
          <div key={msg.id} className={`chat-bubble role-${msg.role}`}>
            <div className="chat-bubble-body">{msg.content}</div>
            {msg.meta && <span className="chat-bubble-meta">{msg.meta}</span>}
          </div>
        ))}
        {sending && (
          <div className="chat-bubble role-assistant thinking">Thinking...</div>
        )}
        <div ref={bottomRef} />
      </div>

      <div className="quick-prompts">
        {VALIDATION_PROMPTS.map((prompt) => (
          <button
            key={prompt}
            type="button"
            className="prompt-chip"
            disabled={sending}
            onClick={() => void submitPrompt(prompt)}
          >
            {prompt}
          </button>
        ))}
      </div>

      <form className="chat-input-form" onSubmit={handleSubmit}>
        <input
          type="text"
          value={input}
          onChange={(e) => setInput(e.target.value)}
          placeholder="Ask about SELIC, IPCA, USD/BRL, or add/remove a panel..."
          disabled={sending}
          aria-label="Message the AI agent"
        />
        <button type="submit" disabled={sending || !input.trim()}>
          Send
        </button>
      </form>
    </aside>
  );
}
