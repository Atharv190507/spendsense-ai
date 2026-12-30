import { useState, useRef, useEffect, type FormEvent } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import {
  Send,
  Plus,
  Database,
  Sparkles,
  MessageSquare,
  Trash2,
  Copy,
  Check,
} from 'lucide-react';
import { chatApi, type ChatMessage } from '../api/chat';

const STARTER_QUESTIONS = [
  'Why did I spend more on Food this month?',
  'Which budgets are close to their limit?',
  'What are my top 3 merchants this month?',
  'Summarize my 6-month spending trend.',
];

export function ChatPage() {
  const qc = useQueryClient();
  const [activeSessionId, setActiveSessionId] = useState<string | null>(null);
  const [input, setInput] = useState('');
  const [streaming, setStreaming] = useState(false);
  const [streamingText, setStreamingText] = useState('');
  const [activeTools, setActiveTools] = useState<string[]>([]);
  const [chatError, setChatError] = useState('');
  const [localMessages, setLocalMessages] = useState<ChatMessage[]>([]);
  const [copiedId, setCopiedId] = useState<number | null>(null);
  const bottomRef = useRef<HTMLDivElement>(null);

  const sessionsQuery = useQuery({
    queryKey: ['chat-sessions'],
    queryFn: chatApi.listSessions,
  });

  const messagesQuery = useQuery({
    queryKey: ['chat-messages', activeSessionId],
    queryFn: () => (activeSessionId ? chatApi.listMessages(activeSessionId) : Promise.resolve([])),
    enabled: Boolean(activeSessionId),
  });

  useEffect(() => {
    if (messagesQuery.data) setLocalMessages(messagesQuery.data);
  }, [messagesQuery.data]);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [localMessages, streamingText]);

  const startNewChat = () => {
    setActiveSessionId(null);
    setLocalMessages([]);
    setStreamingText('');
    setActiveTools([]);
    setChatError('');
  };

  const copyMessage = async (msg: ChatMessage) => {
    try {
      await navigator.clipboard.writeText(msg.content);
      setCopiedId(msg.id);
      setTimeout(() => setCopiedId(curr => (curr === msg.id ? null : curr)), 1500);
    } catch {
      // Clipboard blocked in restricted contexts
    }
  };

  const sendMessage = async (text: string) => {
    const trimmed = text.trim();
    if (!trimmed || streaming) return;

    setInput('');
    setChatError('');
    setStreaming(true);
    setStreamingText('');
    setActiveTools([]);

    const tempUserMsg: ChatMessage = {
      id: Date.now(),
      role: 'USER',
      content: trimmed,
      toolsUsed: [],
      createdAt: new Date().toISOString(),
    };
    setLocalMessages(prev => [...prev, tempUserMsg]);

    let accumulated = '';
    let collectedTools: string[] = [];
    let resolvedSessionId = activeSessionId;

    await chatApi.streamMessage(activeSessionId, trimmed, evt => {
      if (evt.event === 'session') {
        resolvedSessionId = evt.data.sessionId;
        setActiveSessionId(evt.data.sessionId);
      } else if (evt.event === 'tool') {
        collectedTools = [...collectedTools, evt.data.label];
        setActiveTools(collectedTools);
      } else if (evt.event === 'token') {
        accumulated += evt.data.text;
        setStreamingText(accumulated);
      } else if (evt.event === 'done') {
        const finalTools = evt.data.toolsUsed?.length ? evt.data.toolsUsed : collectedTools;
        if (accumulated.trim()) {
          setLocalMessages(prev => [
            ...prev,
            {
              id: Date.now() + 1,
              role: 'ASSISTANT',
              content: accumulated.trim(),
              toolsUsed: finalTools,
              createdAt: new Date().toISOString(),
            },
          ]);
        }
        setStreamingText('');
        setActiveTools([]);
        qc.invalidateQueries({ queryKey: ['chat-sessions'] });
      } else if (evt.event === 'error') {
        setChatError(evt.data.message);
        if (resolvedSessionId) {
          qc.invalidateQueries({ queryKey: ['chat-messages', resolvedSessionId] });
        }
      }
    });

    setStreaming(false);
  };

  const handleSubmit = (e: FormEvent) => {
    e.preventDefault();
    sendMessage(input);
  };

  const handleDeleteSession = async (id: string) => {
    await chatApi.deleteSession(id);
    if (activeSessionId === id) startNewChat();
    qc.invalidateQueries({ queryKey: ['chat-sessions'] });
  };

  const sessions = sessionsQuery.data ?? [];

  return (
    <div className="grid grid-cols-1 lg:grid-cols-4 gap-5 h-[calc(100vh-8.5rem)] min-h-[540px]">
      {/* Desktop Sessions Sidebar */}
      <aside className="hidden lg:flex flex-col card-surface p-3 overflow-hidden">
        <button type="button" onClick={startNewChat} className="btn-primary w-full mb-3">
          <Plus className="w-4 h-4" /> New chat
        </button>
        <div className="flex-1 overflow-y-auto space-y-1">
          {sessions.length === 0 ? (
            <p className="text-xs text-slate-400 text-center px-2 py-6">
              Your past conversations will appear here.
            </p>
          ) : (
            sessions.map(s => (
              <div
                key={s.id}
                role="button"
                tabIndex={0}
                onKeyDown={e => {
                  if (e.key === 'Enter' || e.key === ' ') setActiveSessionId(s.id);
                }}
                onClick={() => setActiveSessionId(s.id)}
                className={`group flex items-center gap-2 px-2.5 py-2 rounded-xl text-xs cursor-pointer transition-colors ${
                  activeSessionId === s.id
                    ? 'bg-[#ECFEFF] text-[#0E7490] font-semibold ring-1 ring-inset ring-cyan-200/80'
                    : 'text-slate-600 hover:bg-slate-100'
                }`}
              >
                <MessageSquare className="w-3.5 h-3.5 shrink-0" />
                <span className="truncate flex-1">{s.title}</span>
                <button
                  type="button"
                  aria-label={`Delete chat ${s.title}`}
                  onClick={e => {
                    e.stopPropagation();
                    handleDeleteSession(s.id);
                  }}
                  className="opacity-0 group-hover:opacity-100 focus:opacity-100 p-1 rounded text-slate-400 hover:text-red-600 cursor-pointer"
                >
                  <Trash2 className="w-3.5 h-3.5" />
                </button>
              </div>
            ))
          )}
        </div>
      </aside>

      {/* Main Chat Surface */}
      <section className="lg:col-span-3 flex flex-col card-surface overflow-hidden">
        <header className="px-4 sm:px-5 py-3 border-b border-slate-200 flex items-center justify-between gap-2 bg-white">
          <div className="flex items-center gap-2 min-w-0">
            <span className="w-7 h-7 rounded-lg bg-[#ECFEFF] text-[#0E7490] flex items-center justify-center shrink-0">
              <Sparkles className="w-4 h-4" />
            </span>
            <h1 className="font-semibold text-slate-900 truncate">Chat with your money</h1>
          </div>

          <div className="flex items-center gap-2 lg:hidden">
            {sessions.length > 0 && (
              <select
                aria-label="Switch conversation"
                value={activeSessionId ?? ''}
                onChange={e => (e.target.value ? setActiveSessionId(e.target.value) : startNewChat())}
                className="text-xs border border-slate-300 rounded-lg px-2 py-1.5 bg-white max-w-[140px]"
              >
                <option value="">New chat</option>
                {sessions.map(s => (
                  <option key={s.id} value={s.id}>
                    {s.title}
                  </option>
                ))}
              </select>
            )}
            <button
              type="button"
              onClick={startNewChat}
              className="btn-secondary min-h-[2rem] px-2.5 text-xs"
            >
              <Plus className="w-3.5 h-3.5" /> New
            </button>
          </div>
        </header>

        <div className="flex-1 overflow-y-auto p-4 sm:p-5 space-y-4" aria-live="polite">
          {localMessages.length === 0 && !streaming && (
            <div className="h-full flex flex-col items-center justify-center text-center max-w-md mx-auto space-y-5 py-6">
              <div className="w-12 h-12 rounded-2xl bg-[#ECFEFF] border border-cyan-200/70 text-[#0E7490] flex items-center justify-center">
                <Database className="w-6 h-6" />
              </div>
              <div>
                <h2 className="font-bold text-slate-900 text-lg">Ask grounded questions</h2>
                <p className="text-sm text-slate-600 mt-1">
                  Every reply queries your real monthly totals, budgets, and merchants — never guesses.
                </p>
              </div>
              <div className="grid grid-cols-1 gap-2 w-full">
                {STARTER_QUESTIONS.map(q => (
                  <button
                    key={q}
                    type="button"
                    onClick={() => sendMessage(q)}
                    className="text-left text-xs font-medium px-3.5 py-2.5 rounded-xl border border-slate-200 hover:border-cyan-300 hover:bg-[#ECFEFF]/60 text-slate-700 transition-colors cursor-pointer"
                  >
                    {q}
                  </button>
                ))}
              </div>
            </div>
          )}

          {localMessages.map(msg => (
            <div
              key={msg.id}
              className={`flex ${msg.role === 'USER' ? 'justify-end' : 'justify-start'}`}
            >
              <div
                className={`group max-w-[85%] rounded-2xl px-4 py-3 text-sm leading-relaxed space-y-2 ${
                  msg.role === 'USER'
                    ? 'bg-[#0E7490] text-white shadow-sm'
                    : 'bg-slate-100 text-slate-900 border border-slate-200/70'
                }`}
              >
                <div className="whitespace-pre-wrap">{msg.content}</div>
                <div className="flex items-center justify-between gap-2 flex-wrap">
                  {msg.toolsUsed && msg.toolsUsed.length > 0 ? (
                    <div className="flex flex-wrap gap-1.5 pt-0.5">
                      {msg.toolsUsed.map((tool, idx) => (
                        <span
                          key={idx}
                          className="inline-flex items-center gap-1 text-[10px] font-medium px-2 py-0.5 rounded-full bg-white text-[#0E7490] border border-cyan-200"
                        >
                          <Database className="w-2.5 h-2.5" />
                          {tool}
                        </span>
                      ))}
                    </div>
                  ) : (
                    <span />
                  )}

                  {msg.role === 'ASSISTANT' && (
                    <button
                      type="button"
                      onClick={() => copyMessage(msg)}
                      aria-label="Copy response"
                      className="inline-flex items-center gap-1 text-[10px] text-slate-500 hover:text-slate-900 opacity-70 hover:opacity-100 cursor-pointer transition-opacity"
                    >
                      {copiedId === msg.id ? (
                        <>
                          <Check className="w-3 h-3 text-emerald-700" /> Copied
                        </>
                      ) : (
                        <>
                          <Copy className="w-3 h-3" /> Copy
                        </>
                      )}
                    </button>
                  )}
                </div>
              </div>
            </div>
          ))}

          {streaming && (
            <div className="flex justify-start">
              <div className="max-w-[85%] rounded-2xl px-4 py-3 text-sm bg-slate-100 border border-slate-200/70 text-slate-900 space-y-2">
                {streamingText ? (
                  <div className="whitespace-pre-wrap">{streamingText}</div>
                ) : (
                  <div className="inline-flex items-center gap-2 text-xs text-slate-600">
                    <span className="w-2 h-2 rounded-full bg-[#0E7490] animate-ping" />
                    Checking your data…
                  </div>
                )}
                {activeTools.length > 0 && (
                  <div className="flex flex-wrap gap-1">
                    {activeTools.map((t, i) => (
                      <span
                        key={i}
                        className="text-[10px] px-2 py-0.5 rounded-full bg-white border border-cyan-200 text-[#0E7490]"
                      >
                        {t}
                      </span>
                    ))}
                  </div>
                )}
              </div>
            </div>
          )}

          {chatError && (
            <div
              role="alert"
              className="text-xs text-amber-900 bg-amber-50 border border-amber-200 rounded-xl px-4 py-2.5"
            >
              {chatError}
            </div>
          )}
          <div ref={bottomRef} />
        </div>

        <form onSubmit={handleSubmit} className="p-3 border-t border-slate-200 bg-slate-50/70 space-y-1.5">
          <div className="flex gap-2">
            <input
              type="text"
              value={input}
              onChange={e => setInput(e.target.value)}
              placeholder="Ask about your spending…"
              className="field-input flex-1"
            />
            <button
              type="submit"
              disabled={!input.trim() || streaming}
              aria-label="Send message"
              className="btn-primary shrink-0"
            >
              <Send className="w-4 h-4" />
              <span className="hidden sm:inline">Send</span>
            </button>
          </div>
          <p className="text-[10px] text-slate-500 px-1">
            Press Enter to send · Answers rely only on your logged data.
          </p>
        </form>
      </section>
    </div>
  );
}
