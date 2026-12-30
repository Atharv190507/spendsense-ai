# SpendSense AI — Backend Summary

## 1. Overview

SpendSense AI's backend (`com.spendsense`) is a layered Spring Boot monolith built around a single architectural rule:

> **Java computes every rupee. The LLM only explains, categorizes, parses drafts, and answers questions from tool-fetched data.**

Every financial figure — totals, savings rates, month-over-month deltas, budget percentages, and spending anomalies — is computed deterministically in PostgreSQL and Java (`BigDecimal`). Spring AI is strictly isolated behind `ChatClient`, `@Tool`, structured output, and `ChatMemory`, with non-AI fallbacks for every AI capability.

---

## 2. Backend Tech Stack (Pinned & Verified)

| Layer | Technology | Version / Notes |
|---|---|---|
| Language target | Java (LTS) | `21` (`--release 21`, compiled on JDK `26.0.1`) |
| Framework | Spring Boot | `4.2.1` (Spring Framework `7.1.1`) |
| AI Framework | Spring AI | `2.1.1` (BOM-managed; OpenAI & Ollama starters) |
| Security | Spring Security | `7.2.1` + JJWT `0.12.5` (HMAC-SHA256) |
| JSON | Jackson 3 | `tools.jackson.databind.ObjectMapper` (`3.1.9`) |
| Persistence | Spring Data JPA / Hibernate 7 | PostgreSQL `16` + Flyway (`spring-boot-starter-flyway`) |
| Testing | JUnit `6.1.3`, Mockito, Spring Security Test, Testcontainers `1.21.3` | Deterministic stub `ChatModel` in CI (no paid API calls) |
| Packaging & CI | Maven Wrapper, multi-stage `Dockerfile`, `docker-compose.yml`, GitHub Actions | `mvn -B verify` |

*(No Redis dependency in v1; login and AI rate limiters use in-memory sliding/fixed windows.)*

---

## 3. What We Built (Module by Module)

### `com.spendsense.common` — Shared Infrastructure
- **`GlobalExceptionHandler` & `ApiException`:** Translates domain, validation, auth, and unexpected errors into RFC 9457 `ProblemDetail` responses with correlation `traceId`. Uses Spring Framework 7's `HttpStatus.UNPROCESSABLE_CONTENT` (`422`), `409 Conflict`, and `429 Too Many Requests` with `Retry-After` headers. Never leaks internal exception messages on `500`.
- **`CorrelationIdFilter`:** Propagates or generates `X-Correlation-Id` and stores `traceId` in SLF4J MDC.
- **`MoneyUtils`:** Centralizes `INR`, scale `2`, `RoundingMode.HALF_UP`, `ZoneId.of("Asia/Kolkata")`, and `YYYY-MM` period parsing.
- **`AuditableEntity`, `AuditingConfig`, `PageResponse<T>`:** Consistent JPA audit metadata (`created_at`, `updated_at`, `created_by`) and pagination envelope.

### `com.spendsense.user` & `com.spendsense.auth` — Hardened Stateless Auth
- **Access & Refresh Tokens (`JwtService`, `AuthService`, `AuthController`):**
  - Short-lived HMAC-SHA256 access JWT (`15 min`) signed with an env-supplied ≥256-bit Base64 secret (validated fail-fast at startup).
  - Rotating opaque refresh token stored as a SHA-256 hash (`TokenHashUtil`) in `refresh_tokens` inside an `HttpOnly`, `SameSite=Lax` cookie (`path=/api/v1/auth`).
  - **Family-level reuse detection:** Replaying an already-rotated refresh token revokes the entire `family_id` session family.
- **Passwords & Brute-Force Protection:** BCrypt cost `12`; `LoginRateLimiter` allows `5` failed attempts per `(email, IP)` hash per `15` minutes before returning `429`.
- **Decoupled Onboarding Hook:** `register` publishes `UserRegisteredEvent(Long userId)` so the `finance` module seeds default categories without introducing a circular dependency.
- **Security Headers & CORS (`SecurityConfig`):** Stateless sessions, strict single-origin CORS (`Retry-After` & `X-Correlation-Id` exposed), `HSTS`, `X-Content-Type-Options`, `Frame-Options: DENY`, `Referrer-Policy`.

### `com.spendsense.finance` — Core Personal Finance
- **Categories (`CategoryService`, `DefaultCategories`):** Listens for `UserRegisteredEvent` to seed 9 Indian defaults (`Food`, `Transport`, `Rent`, `Bills`, `Shopping`, `Entertainment`, `Health`, `Education`, `Other`). Enforces per-user case-insensitive uniqueness (`409`), ownership (`404`), and blocks deletion if referenced by expenses, income, or budgets (`409`).
- **Expenses & Income (`ExpenseService`, `IncomeService`, `ExpenseSpecifications`, `IncomeSpecifications`):** Full CRUD with dynamic JPA `Specification` filtering (`from`, `to`, `categoryId`, `merchant`, `q`), pagination, tags (`expense_tags`), `source` tracking (`MANUAL` vs `AI_DRAFT`), `amount > 0`, and `date <= today(Asia/Kolkata) + 1`. Updates publish `ExpenseChangedEvent` for **both** old and new `(categoryId, period)` when moved.
- **Budgets & Deduplicated Alerts (`BudgetService`, `BudgetAlertService`):** Monthly per-category limits (`UNIQUE (user_id, category_id, period)`). Listens to `ExpenseChangedEvent` and creates `WARN_80` (`>= 80%`) and `EXCEEDED_100` (`>= 100%`) alerts **at most once per `(budget_id, threshold)`**.

### `com.spendsense.analytics` — Pure SQL/Java Computation
- **`AnalyticsService` & `AnalyticsController`:**
  - `getMonthlySummary`: total income/expense, net savings, savings rate % (`0.00` on zero income), month-over-month deltas, top categories with share %, anomalies, and budget statuses.
  - `getTrends`: 1–24 month category spending series (default `6`).
  - `getCategorySpend` & `getTopMerchants`: reused directly by AI chat tools.
  - **Anomaly detection:** Flags categories where `current > 1.5 × threeMonthAverage`, guarded with `threeMonthAverage > 0` to prevent divide-by-zero and false positives on new categories.

### `com.spendsense.ai` — Grounded Spring AI 2.1.1 Layer
- **Config, Prompts & Rate Limiting (`ai.config`, `ai.prompt`):**
  - Provider-agnostic `ChatClient` bean + `ActiveAiModel` metadata; switches between OpenAI (`spring.ai.model.chat=openai`, default `gpt-4o-mini`) and local Ollama (`local-ai` profile, `spring.ai.model.chat=ollama`, default `llama3.1:8b`) purely by config.
  - `PromptLoader` loads and caches versioned `.st` templates (`parse-expense-v1.st`, `categorize-v1.st`, `insights-v1.st`, `chat-system-v1.st`) enforcing grounding rules and `<USER_INPUT>` / `<DATA>` prompt-injection delimiters.
  - `AiRateLimiter`: thread-safe sliding 60-second window per `userId` (`10` AI calls/minute → `429` with exact `Retry-After` seconds).
- **Natural-Language Parsing (`ai.parse`):**
  - Uses Spring AI structured output (`.entity(RawParsedExpense.class)`) to parse INR phrases (`₹850`, `2k`, `1.5k`, `yesterday`) into a validated `ExpenseDraft` with `promptVersion` and `model`.
  - **Never persists to the database.** Invalid amounts, future dates beyond `today + 1`, or malformed JSON return `422`.
- **Category Suggestion (`ai.categorize`):**
  - Restricts LLM suggestions to the user's own existing categories.
  - Falls back to deterministic `RuleBasedCategorizer` (Indian merchants/keywords: `Swiggy`, `Zomato`, `Blinkit`, `DMart`, `Uber`, `IRCTC`, `FASTag`, `BESCOM`, `JioFiber`, `Airtel`, `Myntra`, `Apollo`, `Udemy`, etc.) whenever the LLM fails or returns an unknown category.
- **Monthly Insights (`ai.insight`):**
  - `formatAggregatesOnly(MonthlySummary)` sends pre-computed aggregates only — **zero raw transaction rows or private notes** leave the database.
  - Cached in `ai_insights` (`UNIQUE (user_id, period)`) with `prompt_version` and `model`; cache hits consume 0 LLM calls and 0 rate-limit tokens.
  - Explicit `regenerate` never overwrites a valid cached AI report if the LLM fails. Falls back to `TemplateInsightFallback` when no cache exists.
- **Chat with Your Money (`ai.chat`):**
  - SSE endpoint (`POST /api/v1/ai/chat`, `text/event-stream`) emitting `session`, `tool`, `token`, `done`, and `error` events.
  - Request-scoped `FinanceTools` (`@Tool` methods: `getMonthlySummary`, `getCategorySpend`, `getBudgetStatus`, `getTopMerchants`, `getTrend`) captures `userId` on the HTTP request thread and exposes **zero** `userId` parameter.
  - JDBC `ChatMemory` (`MessageWindowChatMemory`, max `20` messages, keyed by `userId:sessionId`) plus `chat_sessions` / `chat_messages` persistence with `toolsUsed` provenance.

---

## 4. Database Schema (Flyway Migrations)

| Migration | Tables | Key Constraints / Indexes |
|---|---|---|
| `V1__auth_and_users.sql` | `users`, `refresh_tokens` | `role CHECK ('USER','ADMIN')`, unique `email`, unique `token_hash CHAR(64)`, `family_id` index |
| `V2__finance_core.sql` | `categories`, `expenses`, `expense_tags`, `incomes`, `budgets`, `budget_alerts` | `UNIQUE (user_id, LOWER(name))`, `DECIMAL(12,2) CHECK (amount > 0)`, `ON DELETE RESTRICT` on category FKs, `UNIQUE (user_id, category_id, period)`, `UNIQUE (budget_id, threshold)` |
| `V3__ai_insights_and_chat.sql` | `ai_insights`, `chat_sessions`, `chat_messages`, `SPRING_AI_CHAT_MEMORY` | `UNIQUE (user_id, period)`, widened `conversation_id VARCHAR(128)` for `userId:sessionId` |

---

## 5. REST API Surface

| Method | Endpoint | Purpose |
|---|---|---|
| `POST` | `/api/v1/auth/register`, `/login`, `/refresh`, `/logout` | Registration, login, cookie refresh rotation, session family logout |
| `GET` | `/api/v1/auth/me` | Authenticated user profile |
| `GET/POST/PUT/DELETE` | `/api/v1/categories`, `/categories/{id}` | Category CRUD (`409` delete protection if in use) |
| `GET/POST/PUT/DELETE` | `/api/v1/expenses`, `/expenses/{id}` | Expense CRUD + dynamic filters (`from`, `to`, `categoryId`, `merchant`, `q`, pagination) |
| `GET/POST/PUT/DELETE` | `/api/v1/income`, `/income/{id}` | Income CRUD + same filter model |
| `GET/PUT` | `/api/v1/budgets`, `/budgets/{categoryId}` | Monthly budget status & upsert |
| `GET/POST` | `/api/v1/budgets/alerts`, `/alerts/{alertId}/acknowledge` | Alert listing & acknowledgement |
| `GET` | `/api/v1/analytics/monthly`, `/analytics/trends` | Pure SQL/Java summary, anomalies, and multi-month series |
| `POST` | `/api/v1/ai/parse-expense` | NL text → validated `ExpenseDraft` (no DB write) |
| `POST` | `/api/v1/ai/suggest-category` | Category suggestion (LLM + rules fallback) |
| `GET/POST` | `/api/v1/insights/current`, `/insights/{period}`, `/insights/regenerate` | Cached monthly AI insight + explicit regeneration |
| `GET/DELETE` | `/api/v1/ai/chat/sessions`, `/{id}/messages`, `/{id}` | Session history management (user-scoped) |
| `POST` | `/api/v1/ai/chat` | SSE streaming chat with `@Tool` calls and JDBC memory |

---

## 6. Problems Solved

| Problem in Existing Backends / Trackers | How This Backend Solves It |
|---|---|
| **Hallucinated financial math** | SQL + `BigDecimal` compute every number; the LLM only explains aggregates or reads tool results. |
| **Raw financial data & PII sent to LLMs** | `InsightService.formatAggregatesOnly()` strips every raw transaction row and personal note before prompting. |
| **Prompt injection & cross-user data leaks** | Untrusted text is isolated in `<USER_INPUT>` / `<DATA>` blocks; `FinanceTools` captures `userId` server-side and exposes zero `userId` tool parameter. |
| **Auto-save corruption from bad AI parses** | `ParseExpenseService` never writes to the DB and rejects negative amounts, far-future dates, and malformed JSON with `422`. |
| **Outages / rate limits breaking core finance** | Core CRUD is independent of the LLM; categorization falls back to rules, insights fall back to cache/template, and `local-ai` runs free on Ollama. |
| **Duplicate budget alerts & zero-history crashes** | DB `UNIQUE (budget_id, threshold)` prevents alert spam; anomaly detection guards `threeMonthAverage > 0`. |
| **India-specific edge cases** | `INR`, `DECIMAL(12,2)` (`HALF_UP`), `Asia/Kolkata` rollover, `2k`/`1.5k` notation, and Indian merchant keyword rules. |
| **Vendor lock-in & high API bills** | Provider-agnostic `ChatClient`, monthly insight caching, and per-user `10/min` rate limiting with `Retry-After`. |

---

## 7. Key Learnings (Java, Spring Boot 4 & Spring AI 2.1)

1. **Spring Boot 4.2.1 & Spring Framework 7.1.1 changes:**
   - Modular starters (`spring-boot-starter-webmvc`, `spring-boot-starter-flyway` + `flyway-database-postgresql`).
   - **Jackson 3** namespace changed to `tools.jackson.databind.ObjectMapper`.
   - `HttpStatus.UNPROCESSABLE_CONTENT` replaces deprecated `HttpStatus.UNPROCESSABLE_ENTITY`.
2. **Spring AI 2.1.1 abstractions & real deprecation catch:**
   - `ChatClient` (high-level fluent API: advisors, `.entity()`, `.tools()`, `.stream()`) vs. `ChatModel` (low-level provider interface, ideal for deterministic unit-test stubs).
   - Compiling against `2.1.1` surfaced deprecation-for-removal warnings on `ChatMemory`, `ChatMemoryRepository`, `MessageWindowChatMemory`, and `MessageChatMemoryAdvisor` in favor of Spring AI's newer `SessionService` API (`org.springframework.ai.session.SessionService`).
3. **SSE streaming + Spring Security thread-local safety:**
   - Reactor worker threads can lose `SecurityContextHolder` thread-locals during SSE streaming. Capturing `final Long userId` synchronously on the HTTP request thread inside `FinanceTools` prevents failures and cross-user bugs (verified via `CompletableFuture.runAsync` with cleared `SecurityContextHolder` plus reflection over `@Tool` parameters).
4. **Structured LLM output is still untrusted input:**
   - Even with `.entity(RawParsedExpense.class)`, explicit validation for `amount > 0`, date bounds, and category membership is required to guarantee ledger integrity.
5. **Event-driven monolith decoupling:**
   - Immutable Java `record` events (`UserRegisteredEvent`, `ExpenseChangedEvent`) decouple `auth → finance` and `expense → budget` cleanly without circular dependencies.
6. **Deterministic AI testing & eval harnesses in CI:**
   - Stubbing `ChatModel` lets unit tests and 32-case eval suites verify prompt delimiters, validation, fallback behavior, caching, and rate limits in CI with zero paid API calls.
7. **Money & timezone correctness:**
   - Always store money as `DECIMAL(12,2)` / `BigDecimal` (`HALF_UP`) and compute date cutoffs in `Asia/Kolkata` rather than server UTC.

---

## 8. Verified Test & Build Evidence

| Check | Command / Test | Result |
|---|---|---|
| Dependency resolution | `mvn -B dependency:resolve` | `BUILD SUCCESS` (Boot `4.2.1`, Spring AI `2.1.1`, Security `7.2.1`, Testcontainers `1.21.3`) |
| Compilation | `mvn -B compile` | `BUILD SUCCESS` — **81** Java source files (`--release 21`) |
| Test suite | `mvn -B test` | `BUILD SUCCESS` — **33/33 passed**, `0` failures, `0` errors, `0` skipped |
| Parse eval (stub `ChatModel`) | `AiEvalHarnessTest` (`parse-cases.json`) | **32/32 = 100.0%** (threshold `>= 90%`) |
| Rules fallback eval (real) | `AiEvalHarnessTest` (`categorize-cases.json`) | **31/32 = 96.9%** (threshold `>= 85%`) |

### Not Verified Live in This Session / Next Backend Steps
- Live OpenAI/Ollama evals (`-Dai.eval.live=true`) and Testcontainers PostgreSQL integration tests require an API key/Ollama and a running Docker daemon.
- Planned Phase 2 upgrades: migrate `ChatMemory` to Spring AI 2.1's `SessionService` API, add receipt OCR (multimodal `Media`), bank/UPI CSV import, PGVector RAG over budgeting guides, and Redis-backed distributed rate limiting.
