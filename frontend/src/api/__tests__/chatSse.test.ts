import { describe, it, expect } from 'vitest';
import { parseSseChunk } from '../chat';

describe('parseSseChunk', () => {
  it('parses chunked partial frames and preserves incomplete remainder', () => {
    const part1 = 'event: session\ndata: {"sessionId":"abc"}\n\nevent: tok';
    const first = parseSseChunk(part1);
    expect(first.events).toHaveLength(1);
    expect(first.events[0]).toEqual({ event: 'session', data: { sessionId: 'abc' } });
    expect(first.remainder).toBe('event: tok');

    const part2 = first.remainder + 'en\ndata: {"text":"Hello "}\n\nevent: tool\ndata: {"label":"getCategorySpend"}\n\n';
    const second = parseSseChunk(part2);
    expect(second.events).toEqual([
      { event: 'token', data: { text: 'Hello ' } },
      { event: 'tool', data: { label: 'getCategorySpend' } },
    ]);
    expect(second.remainder).toBe('');
  });

  it('ignores malformed JSON frames without throwing', () => {
    const res = parseSseChunk('event: token\ndata: {broken}\n\nevent: done\ndata: {"sessionId":"x","toolsUsed":[]}\n\n');
    expect(res.events).toEqual([{ event: 'done', data: { sessionId: 'x', toolsUsed: [] } }]);
  });
});
