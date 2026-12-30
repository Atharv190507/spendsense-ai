# SpendSense AI — AI Expense Tracker | Development Plan

| | |
|---|---|
| **Project** | SpendSense AI |
| **Document** | 05 · Development |
| **Version** | 1.0 — Plan |
| **Budget** | ~10–20 hrs/week → **5 weeks** |
| **Stack** | Java 21 · Spring Boot 4.2.1 · **Spring AI 2.1.1** · Spring Security 7 · JPA/Hibernate 7 · PostgreSQL 16 · Flyway · Docker |
| **Companion docs** | `01-PRD.md` · `02-SRS.md` · `03-Architecture.md` · `04-UI-UX.md` |

---

## 1. Environment setup (Day 1)

```bash
# Required: JDK 21 (Temurin), Docker Desktop, IntelliJ IDEA
# Local AI (no API key): install Ollama, pull a small model, e.g.:
ollama pull llama3.1:8b

# Or set a key for OpenAI (production provider):
export OPENAI_API_KEY=sk-...        # environment only — never commit

cd projects/ai-expense-tracker
./mvnw spring-boot:run -Dspring-boot.run.profiles=local,local-ai   # Ollama
./mvnw spring-boot:run -Dspring-boot.run.profiles=local             # OpenAI
```

Project generation: `spring-boot:4.2.1`, Java 21, web, data-jpa, postgresql, security,
validation, actuator, devtools, flyway — then add Spring AI **2.1.1** via BOM:

```xml
<dependencyManagement>
  <dependencies>
    <dependency>
      <groupId>org.springframework.ai</groupId>
      <artifactId>spring-ai-bom</artifactId>
      <version>2.1.1</version>
      <type>pom</type>
      <scope>import</scope>
    </dependency>
  </dependencies>
</dependencyManagement>
<dependencies>
  <!-- production provider -->
  <dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-starter-model-openai</artifactId>
  </dependency>
  <!-- local dev provider (profile-gated) -->
  <dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-starter-model-ollama</artifactId>
  </dependency>
</dependencies>
```

> ⚠️ Set the model explicitly: `spring.ai.openai.chat.options.model=…` (upstream defaults
> change between releases). Verify with `./mvnw dependency:tree -Dincludes=org.springframework.ai`.

## 2. Phased plan

### Phase 0 — Skeleton & auth (Week 1)
- [ ] Generate project (package `com.spendsense`); `docker-compose.yml` (Postgres 16);
      `Dockerfile` multi-stage; GitHub Actions `./mvnw verify`.
- [ ] Base config: `application.yml` (profiles `local` / `local-ai` / `prod`), auditing,
      `ProblemDetail` handler, `PageResponse<T>`.
- [ ] Auth copied from StayHive pattern: register/login/JWT/rotating refresh, BCrypt.
- [ ] Flyway `V1__users.sql` + seed default categories (Food, Transport, Rent, Bills, …).
- [ ] Smoke test: register → login → `GET /me`.

**Deliverable:** secure, runnable skeleton; auth test suite green.

### Phase 1 — Core finance (Week 2)
- [ ] `Category`, `Expense`, `Income` CRUD + filters; `BigDecimal` money; validation.
- [ ] `Budget` + progress calculation; 80%/100% alert detection (`BudgetAlert`).
- [ ] `AnalyticsService`: monthly summary, 6-month trends, anomaly flag (1.5× rule) —
      pure SQL/Java, unit-tested with hand-computed fixtures.
- [ ] Tests: every rule in SRS §2.2, including cross-user `403` and `amount > 0`.

**Deliverable:** a fully working (non-AI) tracker — usable end-to-end via Swagger.

### Phase 2 — AI: parse & categorize (Week 3) ⭐
- [ ] `ChatClient` bean (default options: model, temperature 0.1 for parsing).
- [ ] `POST /ai/parse-expense`: system prompt v1 (`parse-expense-v1.st`) → structured
      `ExpenseDraft` record; parse failures → `422`. **Never auto-saves.**
- [ ] `POST /ai/suggest-category`: LLM suggestion restricted to user's categories;
      rules fallback (keyword map) when LLM fails.
- [ ] **Eval harness:** 30+ parse cases + 30 categorization cases in `src/test/resources/evals/`;
      stub-model CI run; live-model run locally. Gate: parse ≥ 90%, categorize ≥ 85%.
- [ ] Prompt iteration loop: run evals → read failures → edit prompt → re-run. Record versions.

**Deliverable:** NL entry + categorization with measured accuracy.

### Phase 3 — AI: insights & chat (Week 4) ⭐
- [ ] `POST/GET /insights`: generate from `AnalyticsService` aggregates only; cache in
      `AiInsight` (unique user+period); provenance (`promptVersion`, `model`).
- [ ] `POST /ai/chat` (SSE): `ChatClient` + `JdbcChatMemoryRepository` (user:session key),
      `@Tool` beans over `AnalyticsService` (all user-scoped via security context).
- [ ] System prompt for chat: tool-first answers, no invented numbers, note-as-data rule.
- [ ] Resilience: 10 s timeout, 1 retry, fallback messages; AI rate limit 10/min/user.
- [ ] Tests: tool user-scoping, memory isolation between users, LLM-down fallback.

**Deliverable:** grounded insights + chat; LLM failure never breaks the tracker.

### Phase 4 — Frontend & polish (Week 5)
- [ ] React app per `04-UI-UX.md`: dashboard, quick add (form + NL draft), transactions,
      budgets, insights, chat (SSE).
- [ ] README: architecture, prompt design, eval results, how to run with Ollama *and*
      OpenAI; Postman collection; deploy (Render/Railway or Compose).

**Deliverable:** deployed v1 + resume-ready repo.

## 3. API surface

| Method | Path | Auth | Notes |
|---|---|---|---|
| POST | `/api/v1/auth/register`, `/login`, `/refresh`, `/logout` | Public/Cookie | JWT + rotating refresh |
| GET/POST/PUT/DELETE | `/api/v1/expenses` | USER | Filters: from, to, category, merchant, q; paginated |
| GET/POST/PUT/DELETE | `/api/v1/income` | USER | Same filter model |
| GET/POST/PUT | `/api/v1/categories` | USER | Delete blocked if used (`409`) |
| GET/PUT | `/api/v1/budgets` | USER | Per-category monthly limits; progress computed |
| GET | `/api/v1/analytics/monthly?period=2026-01` | USER | Totals, savings rate, top categories |
| GET | `/api/v1/analytics/trends?months=6` | USER | Chart-ready series |
| POST | `/api/v1/ai/parse-expense` | USER | Text → `ExpenseDraft` (no save) |
| POST | `/api/v1/ai/suggest-category` | USER | Description → category suggestion |
| GET | `/api/v1/insights/current` | USER | Cached report or generate |
| POST | `/api/v1/insights/regenerate` | USER | Explicit re-generation |
| POST | `/api/v1/ai/chat` | USER | SSE stream; tools + memory |

## 4. Test strategy

| Level | What | Tools |
|---|---|---|
| Unit | Analytics math, budget alerts, anomaly rule, prompt loading | JUnit 5 + Mockito |
| Integration | Finance flows, auth, user-scoping (`403`) | `@SpringBootTest` + Testcontainers |
| AI (CI) | Parse/categorize against **stub `ChatModel`** — deterministic, free | Spring AI test support |
| AI (local) | Live eval harness vs real model; record accuracy per prompt version | `./mvnw test -Dai.eval.live=true` |
| Resilience | LLM timeout / 500 → fallbacks; rate limit `429` | MockMvc + stub |

Rule: **CI never calls a paid API.** Live AI quality is proven by the eval harness locally.

## 5. Definition of Done (v1)

- [ ] Every FR in `02-SRS.md` implemented and traceable to a test
- [ ] Eval results recorded (parse ≥ 90%, categorize ≥ 85%) with prompt versions
- [ ] AI features degrade gracefully with LLM down (tested)
- [ ] `docker compose up` boots Postgres + app; `./mvnw verify` green
- [ ] README: architecture, prompt design, eval results, run-with-Ollama instructions
- [ ] Deployed live; GitHub Actions badge on repo

## 6. Resume bullets (adapt with measured numbers)

- Built **SpendSense AI**, a Spring Boot 4.2 + Spring AI 2.1 expense tracker with
  natural-language expense entry, AI monthly insights, and a data-grounded finance chat.
- Designed the AI layer so Java computes all financial figures and the LLM only explains
  them; validated prompts with a 30+ case eval harness (≥90% parse accuracy).
- Implemented Spring AI tool calling (`@Tool`) with user-scoped analytics tools and JDBC
  chat memory, plus rules-based fallbacks so the app stays usable when the LLM is down.

## 7. Interview Q&A to prepare

What is `ChatClient` vs `ChatModel`? Structured output / `BeanOutputConverter` · Advisors
& `ToolCallingAdvisor` · why never let the LLM compute totals · prompt injection defence ·
ChatMemory scoping · provider abstraction & swapping OpenAI ↔ Ollama · caching AI reports ·
cost controls & rate limiting · eval-driven prompt development · RAG vs tool calling (when to use each).
