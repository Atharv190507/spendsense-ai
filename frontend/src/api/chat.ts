import { apiFetch, getAccessToken } from './client';

export interface ChatSession {
  id: string;
  title: string;
  createdAt: string;
  updatedAt: string;
}

export interface ChatMessage {
  id: number;
  role: 'USER' | 'ASSISTANT';
  content: string;
  toolsUsed: string[];
  createdAt: string;
}

export type SseEvent =
  | { event: 'session'; data: { sessionId: string } }
  | { event: 'tool'; data: { label: string } }
  | { event: 'token'; data: { text: string } }
  | { event: 'done'; data: { sessionId: string; toolsUsed: string[] } }
  | { event: 'error'; data: { message: string } };

/** Parses complete SSE event blocks from a chunked stream buffer, preserving incomplete remainder. */
export function parseSseChunk(buffer: string): { events: SseEvent[]; remainder: string } {
  const events: SseEvent[] = [];
  const normalized = buffer.replace(/\r\n/g, '\n');
  const blocks = normalized.split('\n\n');
  const remainder = blocks.pop() ?? '';

  for (const block of blocks) {
    if (!block.trim()) continue;
    let eventName = 'message';
    const dataLines: string[] = [];
    for (const line of block.split('\n')) {
      if (line.startsWith('event:')) {
        eventName = line.slice(6).trim();
      } else if (line.startsWith('data:')) {
        dataLines.push(line.slice(5).trim());
      }
    }
    if (dataLines.length === 0) continue;
    try {
      const parsed = JSON.parse(dataLines.join('\n'));
      events.push({ event: eventName as SseEvent['event'], data: parsed } as SseEvent);
    } catch {
      // Ignore malformed frame without breaking the stream
    }
  }
  return { events, remainder };
}

export const chatApi = {
  listSessions: () => apiFetch<ChatSession[]>('/api/v1/ai/chat/sessions'),
  listMessages: (sessionId: string) => apiFetch<ChatMessage[]>(`/api/v1/ai/chat/sessions/${sessionId}/messages`),
  deleteSession: (sessionId: string) => apiFetch<void>(`/api/v1/ai/chat/sessions/${sessionId}`, { method: 'DELETE' }),

  async streamMessage(
    sessionId: string | null,
    message: string,
    onEvent: (evt: SseEvent) => void,
    signal?: AbortSignal,
  ): Promise<void> {
    const token = getAccessToken();
    const res = await fetch('/api/v1/ai/chat', {
      method: 'POST',
      credentials: 'include',
      signal,
      headers: {
        'Content-Type': 'application/json',
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
      },
      body: JSON.stringify({ sessionId, message }),
    });

    if (!res.ok) {
      const text = await res.text();
      let msg = `Chat request failed (${res.status})`;
      try {
        const problem = JSON.parse(text);
        if (problem.detail) msg = problem.detail;
      } catch {
        // ignore
      }
      onEvent({ event: 'error', data: { message: msg } });
      return;
    }

    const reader = res.body?.getReader();
    if (!reader) {
      onEvent({ event: 'error', data: { message: 'Streaming is unavailable in this browser.' } });
      return;
    }

    const decoder = new TextDecoder();
    let buffer = '';
    try {
      while (true) {
        const { value, done } = await reader.read();
        if (done) break;
        buffer += decoder.decode(value, { stream: true });
        const { events, remainder } = parseSseChunk(buffer);
        buffer = remainder;
        for (const evt of events) onEvent(evt);
      }
      if (buffer.trim()) {
        const { events } = parseSseChunk(buffer + '\n\n');
        for (const evt of events) onEvent(evt);
      }
    } catch (err) {
      if ((err as Error).name !== 'AbortError') {
        onEvent({ event: 'error', data: { message: 'Connection interrupted. Refreshing history…' } });
      }
    }
  },
};
