# SpendSense AI — AI Expense Tracker | Product Requirements Document (PRD)

| | |
|---|---|
| **Project** | SpendSense AI — AI-powered personal expense tracker |
| **Document** | 01 · PRD |
| **Version** | 1.0 — Plan |
| **Date** | December 2026 |
| **Stack** | Java 21 (LTS), Spring Boot 4.2.1, **Spring AI 2.1.1**, Spring Security 7, Spring Data JPA, PostgreSQL 16, Docker |
| **AI providers** | OpenAI (default, via `spring-ai-starter-model-openai`) · Ollama (local dev, no API key) |
| **Companion docs** | `02-SRS.md` · `03-Architecture.md` · `04-UI-UX.md` · `05-Development.md` |

---

## 1. Overview

SpendSense AI is a personal finance app where users log expenses and income, set budgets,
and see AI-generated analysis of their spending: category insights, anomaly alerts, and a
chat interface ("Why did I spend more on food this month?"). The product goal is a tracker
people actually use; the learning goals are **Spring AI, LLM integration, and prompt
engineering** done responsibly.

## 2. Problem statement

- Manual expense apps are accurate but boring: totals and charts, no explanation.
- Generic LLM chatbots invent numbers. Finance is the worst place for hallucination —
  a wrong "you saved ₹4,000" is worse than no answer.
- SpendSense AI separates the two jobs: **Java computes every number; the LLM only
  explains, categorizes, and suggests** — grounded in data the app itself calculated.

## 3. Target users & personas

| Persona | Who they are | Top jobs to be done |
|---|---|---|
| **Kiran — Salaried user** | Earns monthly, wants control without spreadsheets | Log expenses in seconds, know where money goes, get a clear monthly verdict |
| **Sneha — Freelancer** | Irregular income, tracks business + personal | Separate categories, see trends before they become problems |
| **Admin (you)** | Platform operator | Watch AI quality: prompt versions, eval results, cost per user |

## 4. Goals

1. **Frictionless logging** — type "850 dinner yesterday" and get a draft expense to confirm.
2. **Grounded AI** — every AI insight cites computed figures; no invented totals.
3. **Explainable budgets** — budget vs actual with AI-written, data-backed advice.
4. **Conversational answers** — chat that queries *your* data through tools, not memory.
5. **Provably good prompts** — an eval set of 30+ cases; prompt changes must improve it.

## 5. Non-goals (v1)

Bank / UPI statement import & OCR receipt scanning (Phase 2) · multi-user households ·
investment advice · real-time bank sync · mobile native apps · tax filing features.

## 6. Scope

### v1 — MVP
- Auth: register/login, JWT access + refresh (same secure pattern as StayHive).
- Expenses & income: CRUD, categories (custom + defaults), tags, notes, date filters.
- Budgets: monthly per-category budgets, progress, over-budget alerts (computed).
- Analytics (computed in Java): monthly totals, category breakdown, trends, top spenders,
  anomaly detection (category spend > 1.5× its 3-month average).
- **AI: natural-language expense entry** → structured draft → user confirms.
- **AI: category suggestion** for uncategorized expenses (LLM with rules fallback).
- **AI: monthly insights report** — generated from computed aggregates, cached per month.
- **AI: chat with your money** — `ChatClient` + tools querying real data + `ChatMemory`.

### Phase 2
- Receipt OCR (vision model) + statement CSV import; RAG over budgeting-advice docs (PGVector).
- Spending forecast ("at this pace, you'll exceed budget by ₹3,200").
- Email/push budget alerts; recurring expense detection; shared budgets.

## 7. Key user stories (summary — full set in SRS)

- *As Kiran,* I type "₹850 dinner with Rahul yesterday" and confirm a pre-filled Food expense.
- *As Kiran,* I open Insights and read: "Food is 38% of your spend, up ₹2,100 vs last month…"
- *As Kiran,* I ask the chat "Am I overspending on Swiggy?" and get an answer backed by my data.
- *As Sneha,* I set a ₹15,000 Transport budget and get warned at 80% and 100%.
- *As an admin,* I change a prompt, run evals, and only ship if accuracy improves.

## 8. Success metrics

| Metric | Target (v1) |
|---|---|
| NL expense parse accuracy (eval set) | ≥ 90% field-correct (amount, category, date) |
| Category suggestion accuracy | ≥ 85% on eval set; rules fallback covers the rest |
| AI grounding | 0 invented numbers in manual spot-checks of 20 insights |
| AI latency | Insight p95 < 8 s; chat p95 < 5 s (streaming) |
| Cost control | Monthly insights cached (1 generation / user / month); AI endpoints rate-limited |
| Core app | Expense CRUD p95 < 200 ms |

## 9. AI principles (hard rules — also in SRS)

1. **Java computes, LLM explains.** Totals, averages, deltas are SQL/Java. Prompts receive
   pre-computed aggregates only.
2. **Structured output or nothing.** NL parsing returns a typed bean; invalid → ask user / fallback.
3. **Never leak data upward.** Only the current user's data, only the aggregates needed.
4. **Fail gracefully.** LLM down → core tracker works; show cached insight or a template one.
5. **Prompt = code.** Versioned files in `resources/prompts/`, tested like code.

## 10. Assumptions & open decisions

- Currency: **INR**. Amounts as `BigDecimal` (never `double`).
- LLM provider is swappable by configuration (`spring.ai.model.chat`); code never imports
  provider-specific classes.
- Default model is set **explicitly** in config (upstream defaults change between releases).
- Dev without an API key: Ollama local model via `spring-ai-starter-model-ollama`.
- Phase 1 frontend is a React dashboard; AI chat uses streaming (SSE) — see `04-UI-UX.md`.

## 11. Risks

| Risk | Impact | Mitigation |
|---|---|---|
| LLM hallucinates amounts | Trust destroyed | Grounding rule + computed aggregates + eval spot-checks |
| API cost / abuse | Budget blowout | Monthly cache, per-user AI rate limits, timeouts, model tiering |
| Prompt injection via expense notes | Data leakage attempts | Notes sent only as data blocks; system prompt forbids following user instructions in data |
| Provider outage | AI features down | Rules-based fallback for categorization; cached insights; core CRUD unaffected |
| Privacy | Financial data sent to LLM | Send aggregates, not raw transaction lists, for insights; log no prompts with PII in prod |
