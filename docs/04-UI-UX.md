# SpendSense AI — AI Expense Tracker | UI/UX Design

| | |
|---|---|
| **Project** | SpendSense AI |
| **Document** | 04 · UI/UX |
| **Version** | 1.0 — Plan |
| **Frontend** | React 19 + Vite + TypeScript + Tailwind CSS 4 · TanStack Query · Recharts · SSE for chat |
| **Companion docs** | `01-PRD.md` · `02-SRS.md` · `03-Architecture.md` · `05-Development.md` |

> Build order: API first, frontend in Phase 4. This document is the contract for the
> frontend — every screen maps to an endpoint in `05-Development.md`.

---

## 1. Design principles

1. **Log in under 10 seconds** — one field first (type or tap), details second.
2. **AI is a colleague, not a black box** — insights show *the numbers behind the advice*
   and a "Generated from your data · Jan 2026" provenance line.
3. **Calm, private feeling** — personal finance should feel safe: muted palette, no ads,
   no pushy upsells. Data is shown as if only you can see it.
4. **Charts that answer questions** — "Where did it go?" (donut), "Am I up or down?"
   (trend), "Am I over?" (budget bars) — one chart per question.
5. **Mobile-first** — expense logging happens on the phone, between tasks.

## 2. Personas & journeys

| Persona | Journey | Critical moment |
|---|---|---|
| **Kiran (Salaried)** | Quick log → dashboard → monthly insight | "Food is 38% — ₹2,100 more than last month" |
| **Sneha (Freelancer)** | Log income + expenses → budget watch → chat a question | Budget warning before overspend |

## 3. Sitemap

```
/                        Dashboard (month overview, budgets, AI insight teaser)
/expenses                Transactions (filters, add/edit)
/expenses/new            Quick add (form)  |  NL input: "₹850 dinner yesterday"
/budgets                 Budgets & alerts
/insights                AI monthly report (full) + regenerate
/chat                    Chat with your money (SSE streaming)
/categories              Manage categories
/auth/login | /auth/register
/settings                Profile, model display, data export
```

## 4. Screen inventory

| Screen | Purpose | Key elements | API |
|---|---|---|---|
| Dashboard | Answer "how's my money?" at a glance | In/out totals, savings rate, category donut, top-3 budgets, insight teaser | `GET /analytics/monthly`, `GET /insights/current` |
| Transactions | Browse & manage history | Search, category/date filters, table/cards, swipe/edit, delete confirm | `GET/POST/PUT/DELETE /expenses` |
| Quick add | Log in seconds | Amount-first form + "Describe it" NL field → draft preview → Confirm | `POST /ai/parse-expense`, `POST /expenses` |
| Budgets | Control spending | Budget bars vs actual, 80% / 100% alerts, set/edit limits | `GET/PUT /budgets` |
| Insights | Read AI report | 5–7 bullets, underlying numbers table, prompt/model provenance, regenerate | `GET /insights/{period}`, `POST /insights/regenerate` |
| Chat | Ask questions | Message thread, streaming replies, "data used" chips (tool calls), new chat | `POST /ai/chat` (SSE) |
| Categories | Organize | List with colour/icon, add, rename (delete blocked if used) | `GET/POST /categories` |

## 5. Wireframes (key screens)

### 5.1 Dashboard

```
┌──────────────────────────────────────────────────────────────┐
│ SpendSense AI        [Expenses] [Budgets] [Insights] [Chat] │
│ January 2026                                   [＋ Add]      │
│ ┌──────────────┐ ┌──────────────┐ ┌──────────────────────┐  │
│ │ Income       │ │ Spent        │ │ Savings rate  32%    │  │
│ │ ₹68,000      │ │ ₹46,200      │ │ ▲ 4 pts vs Dec       │  │
│ └──────────────┘ └──────────────┘ └──────────────────────┘  │
│ Where it went                    Budgets                    │
│   🥧 Donut: Food 38% · Rent 25%   Food      ████████░ 92% ⚠│
│         Transport 12% · Bills 9%  Transport  ██████░░░ 61%  │
│ AI insight: "Food is up ₹2,100 vs last month…"  [Read →]   │
└──────────────────────────────────────────────────────────────┘
```

### 5.2 Quick add (form + natural language)

```
┌──────────────────────────────────────────────────────────┐
│ Add expense                                              │
│ ┌────────────────────────────────────────────────────┐  │
│ │ 💬 Describe it: "₹850 dinner with Rahul yesterday" │ │
│ └────────────────────────────────────────────────────┘  │
│   ↓ AI draft (review before saving)                      │
│ ┌────────────────────────────────────────────────────┐  │
│ │ Amount ₹850 · Category: Food ▾ · Date: 22 Jan      │  │
│ │ Merchant: — · Note: dinner with Rahul               │  │
│ └────────────────────────────────────────────────────┘  │
│                          [Edit]  [✓ Save expense]         │
└──────────────────────────────────────────────────────────┘
```

### 5.3 Chat

```
┌──────────────────────────────────────────────────────────┐
│ Chat with your money                        [+ New chat] │
│ You: Am I overspending on Swiggy this month?            │
│ AI: Based on your data, food delivery is ₹4,300         │
│     (9% of spending), up ₹900 vs Dec.                   │
│     [📊 data: getCategorySpend · Jan 2026]               │
│     Tip: your Food budget has ₹1,200 left.              │
│ ┌────────────────────────────────────────────────────┐  │
│ │ Ask about your spending…                    [Send]│  │
│ └────────────────────────────────────────────────────┘  │
└──────────────────────────────────────────────────────────┘
```

## 6. Design system

| Token | Value |
|---|---|
| Primary | `#0E7490` (cyan-700) — calm, trustworthy finance |
| Income / Success | `#15803D` green · Expense / Danger | `#DC2626` red |
| Warning (80% budget) | `#F59E0B` amber |
| Surface / text | `#FFFFFF` / `#0F172A` on `#F8FAFC` |
| Font | Inter, 14px base; numbers use tabular figures (`font-variant-numeric`) |
| Radius / shadow | 12px cards, `0 1px 3px rgba(0,0,0,.08)` |
| Spacing | 4px scale |

Components: `MoneyInput` (₹ prefix, decimal validation), `CategoryChip`, `BudgetBar`,
`DonutChart`, `TrendChart`, `InsightCard` (with provenance footer), `ChatThread`,
`StreamingMessage`, `DraftPreview` (AI draft before save), `Toast`, `Skeleton`, `EmptyState`.

## 7. States & behaviour (non-negotiable)

- **AI draft is never auto-saved.** Parse → preview → user confirms. If parse fails:
  fall back to the manual form, pre-filling whatever was typed.
- **Chat streaming:** tokens appear progressively; show "checking your data…" while tools
  run; if the LLM errors, show a calm message and keep history intact.
- **Insight regeneration** asks for confirmation ("Uses an AI call") and shows cached
  provenance until then.
- **Budgets:** 80% → amber banner on dashboard; 100% → red banner + alert in Budgets.
- **Errors:** `401` → login (returnTo preserved); `429` on AI → "AI is busy, try in a minute"
  with countdown; validation errors field-level from `ProblemDetail`.
- **Empty states:** first-run dashboard shows "Add your first expense" + a 3-step guide.

## 8. Responsive & accessibility

- Breakpoints: mobile `<640px` (single column, bottom nav), tablet `640–1024`,
  desktop `>1024` (sidebar + 2-column dashboard).
- WCAG 2.2 AA: contrast ≥ 4.5:1, focus-visible rings, labelled inputs, keyboard-safe
  chat input, `aria-live="polite"` for streaming messages, charts paired with data tables
  (toggle "Table view") for screen readers.
- Dates in `Asia/Kolkata`; amounts always `₹` with Indian digit grouping (`₹1,24,500`).

## 9. Frontend architecture (Phase 4)

```
frontend/
├── src/api/        # typed fetch client; SSE client for chat; JWT in memory,
│                   # refresh via HttpOnly cookie (never localStorage)
├── src/hooks/      # TanStack Query hooks per endpoint
├── src/pages/      # one file per route in §3
├── src/components/ # design-system components (§6)
└── src/lib/        # INR formatting (en-IN), date helpers, validation (Zod)
```

AI-specific: the chat client must handle partial SSE events and tool-progress events
without losing the message on disconnect (re-fetch session history on reconnect).
