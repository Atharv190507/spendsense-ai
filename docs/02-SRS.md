# SpendSense AI — AI Expense Tracker | Software Requirements Specification (SRS)

| | |
|---|---|
| **Project** | SpendSense AI |
| **Document** | 02 · SRS |
| **Version** | 1.0 — Plan |
| **Stack** | Java 21, Spring Boot 4.2.1, Spring AI 2.1.1, Spring Security 7, Spring Data JPA / Hibernate 7, PostgreSQL 16, Flyway |
| **Companion docs** | `01-PRD.md` · `03-Architecture.md` · `04-UI-UX.md` · `05-Development.md` |

---

## 1. Introduction

### 1.1 Purpose
This SRS defines *what* SpendSense AI must do. *How* (incl. Spring AI integration) is in
`03-Architecture.md`; *when* it is built is in `05-Development.md`.

### 1.2 Definitions

| Term | Meaning |
|---|---|
| **Expense / Income** | A dated money movement with amount, category, merchant, note |
| **Budget** | Monthly limit per category (or overall) with alert thresholds (80% / 100%) |
| **Insight** | AI-written monthly report generated from computed aggregates |
| **Tool** | A `@Tool` method the LLM may call to fetch real data (e.g. `getMonthlySummary`) |
| **Grounding** | Restricting the LLM to numbers supplied by the app in the prompt |
| **Eval set** | Fixed set of 30+ test inputs with expected outputs, run against prompts |

### 1.3 System context

```
        ┌──────────┐      HTTPS/JSON      ┌────────────────────┐
  User ─┤  Web UI  ├────────────────────►│  SpendSense API    │
        ┤ (React)  │  JWT Bearer         │  Spring Boot 4.2   │
        └──────────┘  + SSE for chat     │  Spring AI 2.1.1   │
                                         └──────┬───────┬────┘
                                          PostgreSQL 16  LLM provider
                                          (users,        OpenAI / Ollama
                                           expenses,      (ChatClient)
                                           insights,      ── cached monthly
                                           chat memory)   insights in DB
```

## 2. Functional requirements

Priority: **M**ust / **S**hould / **C**ould.

### 2.1 Accounts & security

| ID | Requirement | Pri | Acceptance criteria |
|---|---|---|---|
| FR-AUTH-01 | Register / login with JWT access + rotating refresh token | M | Same guarantees as StayHive auth (BCrypt, rotation, reuse detection) |
| FR-AUTH-02 | All financial data strictly scoped to the authenticated user | M | Cross-user access by id → `403`/`404` (never leak existence); tested |
| FR-AUTH-03 | AI endpoints rate-limited per user | M | >10 AI calls/min → `429` with retry guidance |

### 2.2 Core finance

| ID | Requirement | Pri | Acceptance criteria |
|---|---|---|---|
| FR-EXP-01 | Create/read/update/delete expenses & income | M | Amount > 0, `BigDecimal`; date ≤ today + 1 day; validation → `422` |
| FR-EXP-02 | Categories: system defaults + user-created; colour/icon | M | Deleting a category with expenses → `409` |
| FR-EXP-03 | Filter expenses by date range, category, merchant, search | M | Paginated; filters combinable |
| FR-EXP-04 | Monthly summary: total in/out, savings rate, top categories | M | Computed by SQL/Java only — never by LLM |
| FR-EXP-05 | Trends: last 6 months totals by category | M | Chart-ready response (`[{month, category, total}]`) |
| FR-BUD-01 | Monthly budget per category; progress % | M | Over 100% flagged in list |
| FR-BUD-02 | Budget alerts at 80% and 100% | M | Alert record created once per threshold; surfaced on dashboard |
| FR-ANL-01 | Anomaly detection: category > 1.5× its 3-month average | S | Flagged in summary with the computed baseline |

### 2.3 AI features

| ID | Requirement | Pri | Acceptance criteria |
|---|---|---|---|
| FR-AI-01 | Natural-language expense entry | M | "₹850 dinner yesterday" → draft `{amount, category, date, merchant, note}`; user confirms before save |
| FR-AI-02 | Structured output only for parsing | M | Invalid/unparseable → `422` with friendly message; never saves automatically |
| FR-AI-03 | Category suggestion | M | Suggests from existing categories only; rules fallback when LLM unavailable |
| FR-AI-04 | Monthly insights report | M | Generated from computed aggregates; cached (1 generation/user/month); regenerate is explicit |
| FR-AI-05 | Chat with your money | M | Answers via tools fetching real data; memory scoped per user+session; streaming SSE |
| FR-AI-06 | AI advice grounded in data | M | Prompt contains computed figures; system prompt forbids inventing numbers; spot-checks in evals |
| FR-AI-07 | Graceful degradation | M | LLM timeout/error → core features unaffected; cached insight or template fallback returned |
| FR-AI-08 | Prompt versioning | M | Prompts are versioned files; every insight records `promptVersion` + `model` |
| FR-AI-09 | AI eval harness | M | 30+ cases for parsing & categorization; run locally / CI with a stub model; results recorded |

## 3. Non-functional requirements

| ID | Category | Requirement | Target |
|---|---|---|---|
| NFR-01 | Performance | Core CRUD p95 | < 200 ms |
| NFR-02 | Performance | AI insight p95 | < 8 s; chat first token < 2 s (streaming) |
| NFR-03 | Cost | Insight generation | Cached per user/month; AI rate-limited per user |
| NFR-04 | Reliability | LLM failure | Fallback paths for every AI feature; core app independent of LLM |
| NFR-05 | Security | Data minimization | Insights receive aggregates, not raw rows; no PII in logs |
| NFR-06 | Security | Prompt injection resistance | Expense notes treated as data, not instructions; system prompt enforces this |
| NFR-07 | Security | Secrets | API keys via environment only; never in repo or frontend |
| NFR-08 | Maintainability | Provider-agnostic AI code | Only `ChatClient` used; provider swapped by config |
| NFR-09 | Testability | AI logic testable without paid calls | Mock `ChatModel` / stub responses in unit & integration tests |
| NFR-10 | Accessibility | UI keyboard & screen-reader usable | WCAG 2.2 AA (see UI/UX doc) |

## 4. Data requirements (summary — full model in Architecture §4)

Entities: `User`, `RefreshToken`, `Category`, `Expense`, `Income`, `Budget`, `BudgetAlert`,
`AiInsight` (cached report + provenance), `ChatSession`, `ChatMessage`.
Money: `DECIMAL(12,2)` + currency `INR`. Amounts never `FLOAT`/`DOUBLE`.

## 5. External interfaces

| Interface | Purpose | Notes |
|---|---|---|
| LLM provider (OpenAI / Ollama) | Chat completions via Spring AI `ChatClient` | Timeout 10 s, 1 retry; explicit model in config |
| PostgreSQL 16 | System of record + chat memory store | Flyway owns schema |
| Redis | Optional (Phase 2) | Rate limiting & insight cache if needed |

## 6. Traceability (PRD → SRS)

| PRD goal | SRS requirements |
|---|---|
| Frictionless logging | FR-AI-01, FR-AI-02, FR-AI-03 |
| Grounded AI | FR-AI-04, FR-AI-05, FR-AI-06, NFR-05, NFR-06 |
| Explainable budgets | FR-BUD-01, FR-BUD-02, FR-ANL-01 |
| Conversational answers | FR-AI-05 |
| Provably good prompts | FR-AI-08, FR-AI-09 |

## 7. Constraints & assumptions

- Java 21 LTS, Spring Boot 4.2.1, Spring AI **2.1.1** (built on Boot 4.2.1), Spring Security 7.
- Monolith, layered by domain: `auth`, `finance` (expense/income/budget), `analytics`, `ai`.
- INR only in v1. Dev mode must work without a paid API key (Ollama).
- No bank integration in v1; users enter data manually or via NL entry.
