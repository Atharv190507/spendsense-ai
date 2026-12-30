# SpendSense AI — Architecture, Implementation Summary & Competitor Comparison

**Version:** 1.0 (MVP Complete) · **Date:** December 2026  
**Stack:** Java 21 target · Spring Boot 4.2.1 · Spring AI 2.1.1 · Spring Security 7.2.1 · Spring Framework 7.1.1 · Hibernate 7 · Flyway · PostgreSQL 16 · React 19 · Vite 6 · TypeScript 5.7 · Tailwind CSS 4 · React Bits

---

## 1. What We Built (End-to-End Summary)

SpendSense AI is a full-stack personal expense tracker designed around a single non-negotiable engineering rule:

> **Java computes every rupee; the LLM only explains, categorizes, parses drafts, and answers questions from tool-fetched aggregates.**

### Backend Architecture (`com.spendsense`)
| Module | Responsibility | Key Files |
|---|---|---|
| `common` | RFC 9457 `ProblemDetail` error handling (`422 UNPROCESSABLE_CONTENT`, `429` + `Retry-After`), correlation IDs, JPA auditing, `BigDecimal` INR helpers (`Asia/Kolkata`) | `GlobalExceptionHandler`, `ApiException`, `MoneyUtils`, `PageResponse` |
| `user` & `auth` | Hardened stateless JWT (15 min) + `HttpOnly` rotating refresh cookie with `family_id` reuse detection, BCrypt-12, in-memory login rate limiter (`5 fails / 15m`), `UserRegisteredEvent` hook | `SecurityConfig`, `JwtService`, `AuthService`, `AuthController`, `LoginRateLimiter` |
| `finance` | User-scoped categories (9 Indian defaults seeded on signup, `409` delete protection), expenses & income CRUD with dynamic JPA Specifications, tags, monthly budgets, deduplicated `80%` / `100%` alerts | `CategoryService`, `ExpenseService`, `IncomeService`, `BudgetService`, `BudgetAlertService`, `DefaultCategories` |
| `analytics` | Pure SQL/Java math: monthly summary, savings rate, month-over-month deltas, top merchants, 6-month trends, and `> 1.5×` 3-month-average anomaly detector (zero-history safe) | `AnalyticsService`, `AnalyticsController`, `AnalyticsDtos` |
| `ai.config` & `ai.prompt` | Provider-agnostic `ChatClient` + JDBC `ChatMemory` (`maxMessages=20`), versioned `.st` prompts with `<USER_INPUT>`/`<DATA>` injection delimiters, sliding-window AI rate limiter (`10/min/user`) | `AiConfig`, `AiProperties`, `AiRateLimiter`, `PromptLoader` |
| `ai.parse` | Natural-language entry → validated `ExpenseDraft` with `promptVersion` + `model`. **Never auto-saves.** Bad LLM outputs map to `422`. | `ParseExpenseService`, `ExpenseDraft` |
| `ai.categorize` | LLM category suggestion restricted to user's own categories; seamless `RuleBasedCategorizer` fallback (96.9% accuracy on 32 Indian-finance descriptions). | `CategorizeService`, `RuleBasedCategorizer` |
| `ai.insight` | Monthly report generated strictly from aggregates (zero raw notes sent), cached per `(user_id, period)`, safe regenerate (never clobbers valid cache on error), offline `TemplateInsightFallback`. | `InsightService`, `TemplateInsightFallback`, `AiInsight` |
| `ai.chat` | SSE streaming `ChatClient` + request-scoped `FinanceTools` (`userId` captured on HTTP thread, zero `userId` parameter on `@Tool` methods) + `chat_sessions`/`chat_messages` persistence. | `FinanceTools`, `ChatService`, `ChatController` |

### Database Migrations (Flyway)
- `V1__auth_and_users.sql` — `users`, `refresh_tokens` (`family_id`, `token_hash` CHAR(64), rotation links)
- `V2__finance_core.sql` — `categories` (case-insensitive unique index per user), `expenses` (`DECIMAL(12,2)`, `CHECK (amount > 0)`, `source`), `expense_tags`, `incomes`, `budgets`, `budget_alerts` (`UNIQUE (budget_id, threshold)`)
- `V3__ai_insights_and_chat.sql` — `ai_insights` (`UNIQUE (user_id, period)`), `chat_sessions`, `chat_messages`, `SPRING_AI_CHAT_MEMORY` (widened `conversation_id VARCHAR(128)` for `userId:sessionId`)

### Frontend Architecture (`frontend/`)
- **React 19 + Vite 6 + TypeScript 5.7 + Tailwind CSS 4 + TanStack Query 5 + Recharts 2 + Zod 3**
- **Live React Bits Components** pulled directly from `https://reactbits.dev/r/`:
  - `CountUp.tsx` — smooth INR KPI odometer counters on Dashboard
  - `BlurText.tsx` — crisp word-stagger headline reveal on Login brand showcase
  - `SpotlightCard.tsx` — pointer-reactive calm cyan/emerald/red sheen on KPI & AI Insight cards
  - `ShinyText.tsx` — subtle light sweep on the `"Java computes · AI explains"` badge
  - `BorderGlow.tsx` — interactive edge glow on the AI Draft confirmation card (`DraftPreview`)
- **Visual Direction:** Calm, high-trust fintech palette inspired by modern MotionSites SaaS hero typography (`Plus Jakarta Sans` + `Inter` with `tabular-nums`, `#0E7490` cyan-700 primary, `#F8FAFC` slate surface, dark cyan/emerald auth mesh). *(Note: MotionSites' free `sellix` prompt informed typography/spacing polish; `DESIGN.md` and premium templates require a Studio plan at https://studio.motionsites.ai/pricing.)*
- **Security & Accessibility:** In-memory JWT only (never `localStorage`), `HttpOnly` refresh cookie retry queue, WCAG 2.2 AA `"Table view"` toggles on both Donut and Trend charts, `aria-live="polite"` on SSE streaming chat, `prefers-reduced-motion` support, `en-IN` lakh/crore formatting, and `Asia/Kolkata` rollover handling.

---

## 2. How SpendSense AI Compares to Existing Spend Analysis Trackers

| Problem in Existing Trackers | Typical Apps (Money Manager, Mint/YNAB, Spreadsheets, Generic LLM Wrappers) | How SpendSense AI Solves It |
|---|---|---|
| **Hallucinated financial numbers** | Generic AI chatbots ("upload your CSV to ChatGPT") invent totals, mis-sum rupees, or confuse months. | **Java computes, LLM explains.** `AnalyticsService` uses `BigDecimal` + SQL `SUM`/`GROUP BY`. Prompts only receive pre-computed aggregates; chat tools query PostgreSQL directly. |
| **Raw financial data & PII sent to AI** | Most AI wrappers dump entire raw transaction lists and private notes into LLM prompts. | **Strict data minimization (`NFR-05`).** `InsightService.formatAggregatesOnly()` strips every raw row and expense note before calling the LLM. |
| **Prompt injection & cross-user leaks** | Naive agent designs pass `userId` as an LLM tool parameter or rely on thread-locals that break under SSE async threads. | **`FinanceTools` captures `userId` on the HTTP thread** before streaming begins, exposes **zero** `userId` tool parameter, and wraps untrusted text in `<USER_INPUT>` / `<DATA>` delimiters. |
| **Silent AI parsing errors corrupting ledgers** | Auto-saving parsed SMS/NL expenses silently records wrong amounts or wrong dates. | **Draft-first workflow.** `ParseExpenseService` never writes to DB; malformed/negative/future outputs become `422`. User confirms or edits via `DraftPreview`. |
| **Useless when AI provider is down or rate-limited** | Cloud-only AI trackers break completely on API outages, 429s, or missing API keys. | **Layered fallbacks.** `RuleBasedCategorizer` (96.9% on Indian-finance evals), `TemplateInsightFallback`, non-clobbering cache on failed regenerate, and Ollama `local-ai` profile with zero API cost. |
| **No proof that prompt changes help** | Prompts are hardcoded inline strings changed by vibes. | **Prompts = versioned code.** Stored in `resources/prompts/*-v1.st`, tracked on every `AiInsight` row, and gated by a 32-case parse + 32-case categorize eval harness. |
| **Duplicate alert spam** | Crossing an 80% or 100% budget fires repeated warnings on every new transaction. | **Idempotent alert ledger.** `UNIQUE (budget_id, threshold)` guarantees at most one `WARN_80` and one `EXCEEDED_100` alert per budget period. |
| **False-positive anomalies on new categories** | Naive `spend > 1.5 × avg` triggers divide-by-zero or flags every ₹10 coffee in month 1. | **Zero-history guard.** Requires `threeMonthAverage > 0` before flagging `> 1.5×` spikes. |
| **Poor Indian personal finance ergonomics** | US/EUR-centric formatting (`$124,500`), UTC date glitches around midnight IST, no Indian merchants. | **India-native defaults.** INR (`₹`), `en-IN` lakh/crore grouping (`₹1,24,500`), `Asia/Kolkata` rollover, `2k`/`1.5k` parsing, and Indian merchant rules (`Swiggy`, `Zomato`, `Blinkit`, `IRCTC`, `FASTag`, `BESCOM`, `JioFiber`). |

---

## 3. Verification Evidence & Known Notes

### Verified in this Session
- **Backend compilation:** `mvn -B compile` → **81 source files compiled** with `--release 21` (JDK 26.0.1 runtime).
- **Backend test suite:** `mvn -B test` → **33/33 passed**, `0` failures, `0` errors.
  - `PARSE EVAL (parse-expense-v1)`: **32/32 = 100.0%** (stub `ChatModel` deterministic CI mode).
  - `CATEGORIZE RULES EVAL (fallback)`: **31/32 = 96.9%** (real `RuleBasedCategorizer`).
- **Frontend tests & production build:** `npm test` → **4/4 test files, 7/7 tests passed**; `tsc -b && vite build` → **built cleanly in 16.52s** (`dist/assets/index-Ll2XWXPN.css` 36.66 kB, `dist/assets/index-5VXJ7r1S.js` 1,040.93 kB).

### Honest Limitations / Next Steps (Phase 2)
- Testcontainers PostgreSQL integration tests were declared in `pom.xml` but require Docker Desktop running to execute locally (unit/service/eval suites run cleanly without Docker).
- Spring AI **2.1.1** marks `ChatMemory`, `MessageWindowChatMemory`, and `MessageChatMemoryAdvisor` deprecated for removal in favor of the new Session API — migrated cleanly in a future upgrade.
- Phase 2 roadmap: Receipt OCR (vision model), bank/UPI CSV import, PGVector RAG over budgeting advice, spending pace forecast, and Redis-backed distributed rate limiting.
