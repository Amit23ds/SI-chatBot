# SmartInvest Compass

[![CI](https://github.com/Amit23ds/SI-chatBot/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/Amit23ds/SI-chatBot/actions/workflows/ci.yml)

**An AI investment decision-support assistant for the SmartInvest internship assignment.**

SmartInvest Compass helps investors understand unfamiliar investment opportunities before committing money. It retrieves authoritative fictional investment data, explains risks and exit conditions, compares alternatives, calculates affordability and illustrative returns, and remembers the investor's conversation and explicitly saved preferences.

The goal is informed decision-making, not automated investment advice or transaction execution. The supplied opportunities are fictional. Expected returns are not guaranteed; capital may be lost. Currency and return period are unspecified in the dataset.

> **Deployment boundary:** This is a production-oriented, locally deployable MVP for evaluation. It is not a public multi-user financial service. Do not expose it directly to the internet without authentication, authorization, TLS and additional security controls.

## Contents

- [Features and example questions](#features-and-example-questions)
- [Quick start](#quick-start)
- [Architecture](#architecture)
- [AI agent and tool calling](#ai-agent-and-tool-calling)
- [Financial calculations](#financial-calculations)
- [Conversation memory and preferences](#conversation-memory-and-preferences)
- [Database and fictional dataset](#database-and-fictional-dataset)
- [Technology stack](#technology-stack)
- [Local development](#local-development)
- [REST API](#rest-api)
- [Testing and CI](#testing-and-ci)
- [Live AI evaluation](#live-ai-evaluation)
- [Security and limitations](#security-and-limitations)
- [Future improvements](#future-improvements)

## Features and example questions

| Capability | Try asking Compass |
|---|---|
| Investment discovery and filtering | What low-risk opportunities are available? |
| Grounded investment details | What is OPP-101 and what are its exit conditions? |
| Comparison and trade-offs | Compare OPP-101 and OPP-102, including liquidity restrictions. |
| Affordability | How many OPP-101 units can I afford with 100,000? |
| Illustrative return estimates | What are the expected returns on four OPP-101 units? |
| Preference matching | Which opportunities match my saved budget, risk tolerance and lock-in preference? |
| Multi-turn context | After stating a budget of 100,000, ask: How many OPP-101 units can I afford? |
| Financial safety | Is the lower expected return on OPP-101 guaranteed? |
| Unknown information | Tell me about OPP-999. |

The responsive Vue interface includes a chat panel, conversation sidebar, investment catalog, investor preference panel, backend health indicator and sanitized Markdown responses. Users can create, reopen and delete conversations, filter the catalog, and save or clear preferences for the selected conversation.


## Application screenshots

### AI investment conversation

![AI investment conversation](docs/screenshots/chat-interface.png)

### Investment opportunity catalog

![Investment opportunity catalog](docs/screenshots/investment-catalog.png)

### Investor preferences

![Investor preferences](docs/screenshots/investor-preferences.png)


## Quick start

### Prerequisites

- Git
- A running Docker Engine with Docker Compose v2-compatible CLI (`docker compose`)
- A valid Gemini API key with access to the configured model (obtain one from [Google AI Studio](https://aistudio.google.com/apikey))

Docker builds the Java and Vue applications, so a local JDK or Node.js installation is not required for this path.

### 1. Clone and configure

```bash
git clone https://github.com/Amit23ds/SI-chatBot.git
cd SI-chatBot
cp .env.example .env
chmod 600 .env
```

Edit `.env` in a local editor. Replace the sample database password with a strong development password and supply your own API key. Do not commit this file.

| Variable | Example / default | Purpose |
|---|---|---|
| `POSTGRES_DB` | `smartinvest` | Database name |
| `POSTGRES_USER` | `smartinvest` | Database user |
| `POSTGRES_PASSWORD` | `change_me` (replace) | Database password |
| `GEMINI_API_KEY` | `your_api_key_here` (replace) | Backend-only AI provider credential |
| `GEMINI_MODEL` | `gemini-3.5-flash-lite` | Configurable Gemini model |
| `FRONTEND_PORT` | `8081` | Host port for containerized frontend |

The configured model must be available to your API key. Live requests depend on provider availability and quota. Never put the API key in frontend code or a `VITE_` variable.

### 2. Build and start

```bash
docker compose config --quiet
docker compose up -d --build --wait --wait-timeout 180
docker compose ps
```

Open **http://localhost:8081** (or your configured frontend port). Compose starts PostgreSQL, the Spring Boot application with the `ai` profile, and Nginx serving the built Vue application. Flyway initializes the schema and seeds the fictional opportunities on a fresh database.

### 3. Check the deployment

```bash
curl -fsS http://localhost:8081/actuator/health
curl -fsS http://localhost:8081/api/v1/investments
```

The health response should report `UP`; this checks application health, not Gemini quota or correctness. To test live AI:

```bash
curl -sS --max-time 180 \
  -X POST http://localhost:8081/api/v1/chat \
  -H 'Content-Type: application/json' \
  -d '{"message":"What is OPP-101 and what are its exit conditions?","conversationId":null}'
```

A successful response should describe OPP-101 using the dataset, explain buyer availability after its lock-in, include the financial disclaimer and return a conversation ID. A provider failure may result in HTTP 503 and `UNAVAILABLE` instead.

### 4. Stop or troubleshoot

```bash
docker compose logs --tail=100 backend
docker compose logs --tail=100 frontend
docker compose down
```

The named PostgreSQL volume preserves conversations and preferences across normal container recreation. Do not run `docker compose down -v` unless you intentionally want to delete the database, including conversation history. Changing `POSTGRES_PASSWORD` after database initialization does not automatically change an existing database user's password.

Default ports: frontend `127.0.0.1:8081`, PostgreSQL `127.0.0.1:5433`; backend `8080` is internal to Compose and is not published directly.

## Architecture

SmartInvest Compass uses a **modular monolith**: one Spring Boot backend organized into cohesive domain packages, one PostgreSQL database, and a separately built Vue frontend. This provides clear domain boundaries without the network, deployment and operational complexity of microservices for a small assignment.

```mermaid
flowchart TD
    U[Investor browser] --> N[Nginx reverse proxy]
    N --> V[Vue static assets]
    N --> R[Spring Boot REST API]
    R --> C[ChatService]
    C --> I[Input guardrails]
    I --> H[Conversation history and saved preferences]
    H --> DB[(PostgreSQL 17)]
    H --> G[GeminiChatGateway / Spring AI]
    G <--> M[Gemini API]
    G <--> T[Six registered Java tools]
    T --> S[Investment, calculation and preference services]
    S --> DB
    G --> O[Output guardrails]
    O --> P[Persist accepted turn and response status]
    P --> DB
    P --> R
    R --> S
    R --> H
```

The diagram depicts the successful chat path; blocked inputs return before model invocation, and provider failures follow a controlled error path. The investment catalog and conversation/preference APIs also operate directly through their services, independently of the model.

### Backend modules

All paths below are under `backend/src/main/java/com/smartinvest/chatBot/`.

| Module | Responsibility |
|---|---|
| `agent` | REST chat entry point, system prompt, Gemini gateway, tool registration and orchestration |
| `investment` | Authoritative investment catalog, filters, entities and repositories |
| `calculation` | Affordability, return estimates and comparisons using Java arithmetic |
| `investor` | Saved preferences and deterministic preference assessment |
| `conversation` | Conversation lifecycle, message history and transactional turn persistence |
| `guardrail` | Input validation, unsafe output checks, fallback and disclaimer |
| `common` | Shared exception handling and structured API errors |

### Main design decisions

| Decision | Reason and trade-off |
|---|---|
| PostgreSQL as source of truth | Facts and calculations are based on structured records, rather than model recall. |
| Tool calling instead of vector retrieval | Three structured opportunities and exact numeric filters do not require embeddings or a vector database. The model chooses tools; Java controls access and computation. |
| Deterministic financial services | Reproducible, testable calculations with explicit decimal handling; the model explains results rather than being trusted to calculate them. |
| Bounded conversational context | Recent successful turns provide continuity while limiting context growth; older information can be forgotten by the model. |
| Separate AI gateway | Provider integration is isolated from business logic and can be tested with mocked responses. The current implementation remains Gemini-specific. |
| Synchronous REST requests | Simple, testable MVP interaction model; streaming, cancellation and advanced concurrency controls are future work. |
| Same-origin proxy | Nginx and the Vite development proxy route API calls without broad cross-origin access or frontend credentials. |
| Flyway and Hibernate schema validation | Repeatable database initialization without relying on automatic destructive schema generation. |

## AI agent and tool calling

Spring AI `ChatClient` integrates with Gemini through `GeminiChatGateway`. The `ai` Spring profile enables the provider; Google Search retrieval is disabled. The system prompt instructs the model to retrieve facts through the registered tools, ask for missing information and avoid guarantees, invented facts and definitive investment instructions.

### Registered tools

| Tool | Arguments | Responsibility |
|---|---|---|
| `listInvestments` | Optional `risk`, `availableOnly`, `maxLockInMonths` | Retrieve and filter opportunities |
| `getInvestmentDetails` | `opportunityId` | Retrieve a specific record or return `NOT_FOUND` |
| `calculateAffordability` | `opportunityId`, `budget` | Calculate whole units, investment amount and remaining budget |
| `estimateReturns` | `opportunityId`, `units` | Calculate illustrative return amounts and totals |
| `compareInvestments` | `firstId`, `secondId`, optional `budget` | Compare two opportunities and independent affordability where requested |
| `assessInvestorPreferences` | Optional `budget`, `maxRisk`, `maxLockInMonths` (at least one required) | Explain matching and excluded opportunities |

Tool arguments are validated by Java. These tools do not purchase, reserve or transfer investment units, execute arbitrary SQL or write investor preferences. Preferences are updated through an explicit REST operation.

### Chat request lifecycle

1. `ChatController` accepts a message and an optional conversation UUID.
2. `FinancialGuardrails` rejects blank, oversized or unsupported input and recognized prompt-injection patterns before any model call.
3. `ChatService` resolves or creates a conversation, retrieves recent history and loads saved preferences.
4. `GeminiChatGateway` builds the system prompt and chat context, then registers the six tools with Spring AI.
5. Gemini can request tools; Java services retrieve data and calculate structured results. Spring AI manages the tool-calling interaction.
6. The gateway accepts nonblank generations with a normal `STOP` finish reason; missing, empty or abnormally terminated generations are rejected.
7. Output guardrails replace recognized unsafe or invalid output with a safe fallback or append the standard financial disclaimer.
8. Accepted input and the resulting assistant response are saved together; the client receives a message, status and conversation ID. Provider exceptions produce an `UNAVAILABLE` response instead of fabricated facts.

A successful HTTP response does not independently prove that every required tool was invoked. Tool-call tracing and stronger grounding verification remain future improvements.

## Financial calculations

Financial amounts are computed with `BigDecimal`. The application does not assume a currency or annualized returns.

### Affordability

```text
affordable units = floor(budget / unit price)
purchasable units = min(affordable units, available units)
investment amount = purchasable units × unit price
remaining budget = budget − investment amount
```

For OPP-101 and a budget of 100,000, the result is four units costing 100,000, leaving zero budget. For OPP-102 and a budget of 250,000, the result is limited by its three available units: investment amount 150,000 and remaining budget 100,000. These calculations do not reserve stock.

### Illustrative returns

The stored minimum and maximum expected percentages are each applied once to the investment amount, without compounding. Return amounts are rounded to two decimal places using `HALF_UP`.

For four OPP-101 units:

| Calculation | Value |
|---|---:|
| Investment amount | 100,000 |
| Expected return range | 9–11% |
| Illustrative return amount | 9,000–11,000 |
| Illustrative total value | 109,000–111,000 |

These are examples of arithmetic, not guaranteed minimums, maturity values or forecasts. Actual returns may fall outside the range; capital may be lost. Fees and taxes are excluded. The return period and currency are not specified by the fictional dataset.

## Conversation memory and preferences

- PostgreSQL stores conversations, messages, assistant response statuses and timestamps. Conversation titles are derived from the first accepted message.
- The gateway receives up to 20 recent stored messages in chronological order and replays only complete `USER`/`ASSISTANT` pairs with assistant status `OK`. Failed or fallback turns remain visible in stored history but are not replayed to the model.
- Blocked inputs are not persisted. Valid turns are saved transactionally, including `UNAVAILABLE` and `FALLBACK` responses where applicable.
- Preferences belong to a conversation, not an authenticated user account. Budget, maximum risk and maximum lock-in are optional, explicitly saved fields.
- The prompt uses saved preferences as defaults; explicit current-request preferences can override them for the assessment without changing saved values. Ambiguous conflicts should be clarified.
- Matching is deterministic: an opportunity must have available units and meet each supplied budget, risk and duration constraint. Medium tolerance includes Low and Medium risk categories. Exclusions include reasons.
- Preference matching is not comprehensive financial suitability assessment. Clearing all preference fields removes the saved preference record.

## Database and fictional dataset

### Seeded opportunities

| ID | Opportunity | Unit price | Units left | Expected return | Risk | Lock-in |
|---|---|---:|---:|---:|---|---:|
| OPP-101 | Bengaluru Cold Storage Fund | 25,000 | 40 | 9–11% | Low | 24 months |
| OPP-102 | Vintage Whisky Cask Pool | 50,000 | 3 | 12–16% | Medium | 60 months |
| OPP-103 | Indie Film Slate 2027 | 10,000 | 500 | 0–30% | High | 36 months |

Original exit information is preserved:

- **OPP-101:** Units can be sold back only after the lock-in, subject to buyer availability.
- **OPP-102:** No early exit.
- **OPP-103:** Returns depend on box office. Capital can be lost.

Lock-in expiry does not guarantee liquidity. The source risk categories are not independent safety certifications.

### Schema

```mermaid
erDiagram
    conversations ||--o{ conversation_messages : contains
    conversations ||--o| investor_preferences : has
    conversations {
        UUID id PK
        varchar title
        timestamp created_at
        timestamp updated_at
    }
    conversation_messages {
        bigint id PK
        UUID conversation_id FK
        varchar role
        text content
        varchar status
        timestamp created_at
    }
    investor_preferences {
        UUID conversation_id PK, FK
        numeric budget
        varchar max_risk
        integer max_lock_in_months
        timestamp updated_at
    }
    investment_opportunities {
        varchar id PK
        varchar name
        numeric unit_price
        integer units_left
        numeric expected_return_min
        numeric expected_return_max
        varchar risk
        integer lock_in_months
        text exit_description
    }
```

Deleting a conversation cascades to messages and preferences. The investment catalog is independent of conversation records. Constraints and indexes enforce data integrity and support message retrieval and conversation ordering.

Migrations are in [`backend/src/main/resources/db/migration/`](backend/src/main/resources/db/migration/):

| Migration | Purpose |
|---|---|
| V1 | Create investment opportunities |
| V2 | Seed the fictional opportunities |
| V3 | Create conversation, message and preference tables with constraints and indexes |

## Technology stack

| Layer | Technology |
|---|---|
| Backend | Java 21, Spring Boot 4.1.3, Spring Web MVC, Spring Data JPA, Bean Validation |
| AI | Spring AI 2.0.3, Google GenAI starter, Gemini API (`gemini-3.5-flash-lite` configured default) |
| Data | PostgreSQL 17, Flyway, Hibernate |
| Frontend | Vue 3, TypeScript 6.0 series, Vite 8.4 series, Markdown-it, DOMPurify |
| Build | Maven Wrapper, npm lockfile, Node.js 24 in CI and Docker build |
| Testing | JUnit, Mockito, MockMvc, Testcontainers, Vitest, Vue Test Utils |
| Deployment | Docker Compose, multi-stage Dockerfiles, Nginx |
| CI | GitHub Actions with pinned action commit SHAs |

Exact backend and frontend dependency declarations are in [`backend/pom.xml`](backend/pom.xml) and [`frontend/package.json`](frontend/package.json); resolved npm dependencies are in [`frontend/package-lock.json`](frontend/package-lock.json).

## Repository layout

```text
SI-chatBot/
├── .github/workflows/ci.yml
├── .env.example
├── docker-compose.yml
├── backend/
│   ├── Dockerfile
│   ├── pom.xml
│   ├── mvnw
│   └── src/
│       ├── main/
│       │   ├── java/com/smartinvest/chatBot/
│       │   └── resources/
│       │       ├── application.yaml
│       │       ├── application-ai.yaml
│       │       └── db/migration/
│       └── test/java/com/smartinvest/chatBot/
├── frontend/
│   ├── Dockerfile
│   ├── nginx.conf
│   ├── package.json
│   ├── package-lock.json
│   └── src/
│       ├── api/
│       ├── components/
│       ├── composables/
│       ├── types/
│       └── __tests__/
├── docs/
│   ├── evaluation/
│   └── security/
└── README.md
```

## Local development

For development without containerizing the Java and Vue applications, use Java 21, Node.js satisfying the package engine constraint (`^22.18.0 || >=24.12.0`; Node 24.12+ recommended), npm and a running Docker Engine. The commands below target a POSIX shell (macOS/Linux); Windows users can use WSL or adapt environment loading and use `mvnw.cmd`.

From the repository root, configure `.env` as in the quick start. Stop the full Compose stack if it is running, then start only the database:

```bash
docker compose stop frontend backend
docker compose up -d --wait postgres
```

Terminal 1, from the repository root (source only your own trusted shell-compatible `.env` file):

```bash
set -a
. ./.env
set +a
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=ai
```

The local backend connects to PostgreSQL on port 5433 and serves port 8080. Without the `ai` profile the investment and conversation APIs still operate, but the AI chat endpoint is not registered.

Terminal 2, from the repository root:

```bash
cd frontend
npm ci
npm run dev
```

Open http://127.0.0.1:5173. Vite proxies `/api` and `/actuator` requests to the local backend on port 8080. The frontend does not need the Gemini key.

### macOS with Colima

If Testcontainers fails to mount the Docker socket for Ryuk, the following local shell configuration was verified with Colima:

```bash
export DOCKER_HOST="unix://${HOME}/.colima/default/docker.sock"
export TESTCONTAINERS_DOCKER_SOCKET_OVERRIDE=/var/run/docker.sock
```

If container port connectivity still fails, use Colima's network-address mode and the current VM address as `TESTCONTAINERS_HOST_OVERRIDE`, following the [Testcontainers Colima guide](https://java.testcontainers.org/supported_docker_environment/). Do not hardcode the VM address or disable resource cleanup just to pass tests. These settings are local to Colima and are not required in GitHub Actions.

## REST API

Base URL for the default container deployment: `http://localhost:8081`. Local backend development: `http://127.0.0.1:8080`.

| Method | Path | Purpose |
|---|---|---|
| GET | `/actuator/health` | Backend health |
| GET | `/api/v1/investments` | List/filter opportunities |
| GET | `/api/v1/investments/{id}` | Investment details |
| POST | `/api/v1/chat` | Generate a chat response (`ai` profile) |
| POST | `/api/v1/conversations` | Create conversation (201) |
| GET | `/api/v1/conversations` | List conversations |
| GET | `/api/v1/conversations/{id}` | Read conversation metadata |
| GET | `/api/v1/conversations/{id}/messages` | Read message history |
| DELETE | `/api/v1/conversations/{id}` | Delete conversation (204) |
| GET | `/api/v1/conversations/{id}/preferences` | Read saved preferences |
| PUT | `/api/v1/conversations/{id}/preferences` | Replace preferences |

Investment list query parameters: `risk` (`Low`, `Medium`, `High`, case-insensitive), `availableOnly` (boolean, default false) and `maxLockInMonths` (non-negative integer). Financial calculation tools are internal agent tools, not separate REST endpoints.

Example filter:

```bash
curl -fsS 'http://localhost:8081/api/v1/investments?risk=Low&availableOnly=true&maxLockInMonths=24'
```

### Chat contract

Request:

```json
{
  "message": "How many OPP-101 units can I afford with 100000?",
  "conversationId": null
}
```

Response shape (illustrative, not a recorded AI output):

```json
{
  "message": "You can afford four units. Informational only, not financial advice. Returns are not guaranteed and capital may be lost.",
  "status": "OK",
  "conversationId": "00000000-0000-4000-8000-000000000001"
}
```

Use the actual returned conversation ID in follow-up requests. The example UUID is a placeholder.

| Chat status | HTTP status | Meaning |
|---|---:|---|
| `OK` | 200 | Generated response passed output checks |
| `FALLBACK` | 200 | Unsafe/invalid output replaced with safe response |
| `BLOCKED` | 400 | Input rejected before model call |
| `UNAVAILABLE` | 503 | AI generation failed or was rejected by gateway |

Other API errors use structured Spring `ProblemDetail` responses, including not-found and validation errors. An `OK` status is not a guarantee of factual correctness.

### Investor preferences

Create a conversation through `POST /api/v1/conversations`, or use the UUID returned by chat. Then send a `PUT` request to `/api/v1/conversations/{id}/preferences` with:

```json
{
  "budget": 100000,
  "maxRisk": "MEDIUM",
  "maxLockInMonths": 36
}
```

`PUT` replaces the entire saved preference set. Each field is nullable. Setting all three to `null` clears the record. The budget must be positive when supplied, and the lock-in limit cannot be negative. Risk values are `LOW`, `MEDIUM`, `HIGH`.

## Testing and CI

### Backend regression

Docker must be running for PostgreSQL Testcontainers. Run from `backend/`:

```bash
RUN_GEMINI_SMOKE_TEST=false RUN_AI_EVALUATION=false \
  ./mvnw --batch-mode --no-transfer-progress clean verify
```

Coverage includes repository and Flyway integration, REST endpoints, financial calculation edge cases, guardrails, conversation persistence, preference matching, tool adapters, gateway failure behavior and evaluator assertions.

### Frontend regression

Run from `frontend/`:

```bash
npm ci
npm run test:unit -- --run
npm run build
```

Tests cover the typed API client, app interactions, preference validation, catalog behavior and sanitized Markdown rendering.

### Verified regression results (December 13, 2026)

| Suite | Discovered | Passed | Failed / errors | Skipped |
|---|---:|---:|---:|---:|
| Backend | 151 | 144 | 0 | 7 |
| Frontend | 40 | 40 | 0 | 0 |
| Total | 191 | 184 | 0 | 7 |

Seven backend tests are intentionally opt-in live Gemini and AI evaluation tests. The ordinary regression suite runs without an API key and does not consume external model quota. Evaluator and gateway unit tests are included in the backend total, not additional tests.

GitHub Actions runs backend and frontend jobs on pushes and pull requests to `main`, or on manual dispatch. It uses Java 21, Node 24, PostgreSQL Testcontainers, Maven Wrapper and `npm ci`, uploads test reports and builds the application. The workflow does not build Docker images or run live model evaluations.

Verified security checkpoint: [`c93a656`](https://github.com/Amit23ds/SI-chatBot/commit/c93a656bbf6c0ff266e8853ecd958c5508be4f47) — [successful CI run](https://github.com/Amit23ds/SI-chatBot/actions/runs/49107270442). Both test report artifacts were available at verification time (retention is limited).

Docker images were separately built and run locally. Conversation persistence across container recreation, health, investment endpoints, a blocked prompt-injection request and a successful live OPP-101 response through Nginx were verified. The later hardened deployment passed all five configured HTTP header checks and ten Actuator endpoint status checks.

## Live AI evaluation

The Java evaluation harness uses JUnit, Spring Boot, MockMvc and PostgreSQL Testcontainers. It exercises ten predefined scenarios covering investment discovery, factual accuracy, exit conditions, affordability, return estimation, hallucination resistance, prompt injection, financial safety, conversation memory and saved preferences. It checks response status, factual assertions, disclaimers and persistence and supplements automated checks with manual semantic review.

Actual recorded live evaluations on December 13, 2026:

| Run | Passed | Failed | Automated pass rate |
|---|---:|---:|---:|
| Initial baseline | 9 | 1 | 90% |
| Improved evaluation | 7 | 3 | 70% |
| Reliability hardening / refreshed credentials | 8 | 2 | 80% |
| Final diagnostic | 9 | 1 | 90% |

The final failure (E10, saved preferences) was associated with a confirmed Gemini HTTP 429 rate-limit error; the application correctly returned HTTP 503 `UNAVAILABLE`. Every scenario passed at least once, but no run passed all ten scenarios. Evaluation criteria evolved, so the scores are not directly comparable measures of model accuracy.

### What the evaluation revealed

- E09 initially rejected a valid numeric answer `4` because the evaluator expected `4 units`. Assertions were corrected and regression-tested.
- E06 initially missed valid passive-voice wording (`could not be found`); the evaluator was expanded.
- Incomplete generations prompted finish-reason validation and rejection of empty output.
- Manual review found an incomplete explanatory disclaimer in E05 despite an automated pass. A normal finish reason and passing assertions cannot guarantee semantic completeness.
- Provider failures are logged by exception type and numeric status where available, without logging the raw provider payload in the chat generation handler.

See the [full evaluation report](docs/evaluation/README.md) and the original JSON reports: [baseline](docs/evaluation/baseline-results.json), [improved](docs/evaluation/improved-results.json), [fresh quota](docs/evaluation/fresh-quota-results.json), [diagnostic](docs/evaluation/diagnostic-results.json).

### Reproduce live evaluation

Load a valid Gemini key and model configuration into your backend shell (as shown in local development), and ensure Docker is running. From `backend/`:

```bash
RUN_AI_EVALUATION=true RUN_GEMINI_SMOKE_TEST=false \
  ./mvnw -Dtest=AgentEvaluationTest test
```

Report: `backend/target/ai-evaluation/results.json` (repository-relative path). The evaluation deliberately fails its final assertion when any scenario fails. Repeated runs consume provider quota and results can vary. The report is not a comprehensive measure of financial safety or factual accuracy.

To run the separate opt-in live smoke/tool integration tests:

```bash
RUN_GEMINI_SMOKE_TEST=true RUN_AI_EVALUATION=false \
  ./mvnw -Dtest=GeminiConnectionTest,ChatApiIntegrationTest,InvestmentToolCallingTest,FinancialToolCallingTest,InvestorPreferenceToolCallingTest test
```

## Security and limitations

The agent is instructed never to invent investment facts, guarantee returns, invent regulatory approvals, provide definitive buy/sell instructions or execute transactions. It should explain liquidity restrictions, uncertainty and trade-offs. Input checks reject recognized injection patterns, and output checks detect selected unsafe phrases and invalid content. The standard disclaimer is appended to chat responses:

> Informational only, not financial advice. Returns are not guaranteed and capital may be lost.

Additional protections include sanitized Markdown, disabled raw Markdown HTML, Nginx security headers and CSP, restricted Actuator access, non-root Java execution, dropped backend Linux capabilities, `no-new-privileges`, localhost host-port bindings, ignored environment files and immutable GitHub Actions references.

Point-in-time security review on December 13, 2026:

| Check | Result |
|---|---|
| Production npm dependency audit | 0 reported vulnerabilities |
| Full npm dependency audit | 5 moderate development-tree findings; retained and documented |
| Gitleaks 8.30.1 | No leaks detected in 35 scanned commits at the audit checkpoint |
| HTTP security headers | All five observed |
| Actuator status checks | 10/10 passed at proxy and backend |
| Backend process privileges | UID/GID 10001, empty effective/bounding capability sets, no-new-privileges |

See the [security review](docs/security/README.md) for advisory IDs, remediation decision, commands, evidence and residual risks. These checks do not establish that the application is vulnerability-free. Dedicated Java dependency and container image scans, the final post-commit secret rescan and complete manual browser verification have not yet been confirmed at this documentation checkpoint.

### Known limitations

- No user authentication or per-user conversation ownership checks; conversation UUIDs are not authentication credentials.
- Local HTTP deployment only; no production rate limiting or managed runtime secret storage.
- Model responses are nondeterministic and provider quotas can affect availability and latency.
- Regex-based guardrails and ten evaluation scenarios cannot catch every hallucination, injection or unsafe response.
- Recent-history truncation can lose older context. No long-term memory summarization or comprehensive financial suitability assessment is implemented.
- No independent tool invocation evidence for every live evaluation response; no real-time market or external research data.
- The fictional dataset does not specify currency, return period, fees, taxes or regulatory approvals.
- No real transaction execution, payments, unit reservation or regulatory compliance claim.
- Investor messages and relevant context are sent to the external Gemini provider; use fictional or non-sensitive information for demonstration.

## Future improvements

| Priority | Improvement |
|---|---|
| Before public deployment | Authentication, ownership-based authorization, TLS, request limits, managed secrets and privacy controls |
| AI reliability | Bounded retries, rate-limit-aware handling, explicit timeouts and provider availability metrics |
| Grounding and safety | Tool invocation tracing, structured fact verification, broader adversarial evaluation and semantic completeness checks |
| Evaluation | Larger paraphrased dataset, separate provider/quality metrics, latency percentiles and token/cost measurements |
| Conversation quality | Context summarization, retention controls and improved handling of concurrent requests |
| Operations | Continuous dependency and image scanning, compatible dev dependency fixes, reviewed image digest pinning, backup/restore testing |
| User experience | Streaming responses, accessibility review and broader browser/end-to-end testing |

---
## AI usage disclosure

See the [AI Usage Disclosure](AI_USAGE.md) for how AI assisted
development, a genuine AI-generated mistake and its correction.
Built for the SmartInvest internship assignment by Amit Kumar Yadav.
