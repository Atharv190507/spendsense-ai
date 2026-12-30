# SpendSense AI — Grounded Personal Expense Tracker

> **Core architectural rule:** **Java computes every rupee. The LLM only explains, parses drafts, and answers questions strictly from computed aggregates.**

Built with **Java 21 target**, **Spring Boot 4.2.1**, **Spring AI 2.1.1**, **Spring Security 7.2.1**, **Spring Data JPA / Hibernate 7**, **Flyway**, **PostgreSQL 16**, and **React 19 + Vite + TypeScript + Tailwind CSS 4 + React Bits**.

---

## Key Features

- **Frictionless Natural-Language Logging** — Type `"₹850 dinner with Rahul yesterday"` or `"2k metro card today"` → Spring AI returns a structured, validated `ExpenseDraft`. **Never auto-saves**; you review, edit, or confirm.
- **Category Suggestion with Rules Fallback** — LLM suggests strictly from *your* categories; if the LLM is unavailable or hallucinates an unknown category, `RuleBasedCategorizer` takes over seamlessly (**96.9%** on 32 Indian-finance cases).
- **Grounded Monthly AI Insights** — Computed in Java (`BigDecimal`, `DECIMAL(12,2)`) using aggregates only (zero raw transaction notes sent to the LLM), cached per `(user_id, period)` in PostgreSQL with `promptVersion` + `model` provenance, plus an offline `TemplateInsightFallback`.
- **Chat with Your Money (SSE Streaming + `@Tool`s + JDBC Memory)** — `FinanceTools` captures `userId` on the HTTP request thread (zero `userId` tool parameter!), survives async SSE thread hops, persists conversation history in PostgreSQL, and surfaces `"data used"` tool chips in the UI.
- **Core Personal Finance** — Expenses, Income, Categories (`409` delete protection if in use), dynamic filters, Monthly Budgets with deduplicated `80%` / `100%` alerts, 6-month trends, and `> 1.5×` 3-month-average anomaly detection.
- **Hardened Security** — Stateless HMAC-SHA256 access JWT (15 min, held **in memory only** on the frontend) + `HttpOnly` rotating refresh cookie with `family_id` reuse detection, BCrypt (cost 12), and sliding-window rate limits (`5 fails/15m` login, `10 calls/min/user` AI → `429` + `Retry-After`).

---

## Run Locally

### 1. Start PostgreSQL 16
```bash
docker compose up -d postgres
```

### 2. Run Backend (Choose Your AI Provider)

**With Ollama (free, local, no API key required):**
```bash
ollama pull llama3.1:8b
mvn spring-boot:run -Dspring-boot.run.profiles=local,local-ai
```

**With OpenAI:**
```bash
# PowerShell
$env:OPENAI_API_KEY="sk-your-key"
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

### 3. Run Frontend
```bash
cd frontend
npm install
npm run dev
```
Open `http://localhost:5173`. Vite proxies `/api` to `http://localhost:8080`.

---

## Verification & Eval Results

Run all checks (CI never requires a paid API key):
```bash
mvn -B test
cd frontend && npm test && npm run build
```

| Suite | Result | Notes |
|---|---|---|
| Backend unit & AI tests (`mvn -B test`) | **33 / 33 passed** | Spring Boot 4.2.1, Spring AI 2.1.1, JUnit 6.1.3 |
| NL Parse Eval (`parse-expense-v1`, 32 cases) | **32 / 32 (100.0%)** | Deterministic stub `ChatModel` CI harness (target ≥ 90%) |
| Categorize Rules Fallback Eval (32 cases) | **31 / 32 (96.9%)** | Real `RuleBasedCategorizer`, zero LLM (target ≥ 85%) |

*(Live LLM accuracy depends on the configured provider model; see `docs/SpendSense-Architecture-and-Comparison.md` for details.)*

---

## Documentation

- [Architecture & Competitor Comparison](docs/SpendSense-Architecture-and-Comparison.md)
- [Java & Spring Boot Learning Guide (PDF)](docs/SpendSense-Java-SpringBoot-Learning-Guide.pdf)
- Product & Spec Docs: `docs/01-PRD.md` through `docs/05-Development.md`
