# Welcome to Give Me The Code
***

## Task
Build a web service around LeetCode's daily coding challenge that:
- consumes LeetCode's own GraphQL API server-side (there is no official REST/OAuth API for this,
  only a community-reverse-engineered GraphQL endpoint the real site itself calls);
- secures every endpoint with JWT-based authentication;
- exposes REST responses that are HATEOAS-driven, not bare JSON;
- tracks per-user challenge history: attempts, successes, and failures.

The hard part isn't any single piece of that - it's that LeetCode has no official API to build
against, so every query had to be found and verified live against the real endpoint; that an async
cache-miss fallback and Spring Security's own authentication filter can silently fight each other
if one specific method isn't overridden; and that "proper error handling with the correct HTTP
code" means auditing every exception Spring itself can throw, not just the ones this app throws on
purpose.

## Description
A RESTful Spring Boot service that tracks a user's attempts at LeetCode's daily coding challenge.

### Features
| Area | Base path | What it does |
|---|---|---|
| **Auth** | `/api/auth` | Stateless JWT register/login. No sessions, no cookies. The only endpoints that don't require a bearer token. |
| **Challenges** | `/api/challenges` | Today's daily challenge, and lookup by id. DB-cached per UTC date (refreshed daily, with a startup warm-up) so the rate-limited LeetCode endpoint is only ever called on a genuine cache miss. |
| **History** | `/api/history` | Record an attempt (append-only, every call creates a new row), list your own history (paginated), and your attempted/succeeded/failed stats. |
| **Me** | `/api/me` | Your own profile, linking/changing your LeetCode username, and your real LeetCode progress. |
| **LeetCode Users** | `/api/leetcode/users` | Public LeetCode profile data for *any* username, not just your own linked one — solved-count breakdown and recent accepted submissions. |
| **LeetCode Problems** | `/api/leetcode/problems` | LeetCode's full public problem catalog: filterable (difficulty, topic tags, free text, premium-only), sortable, and genuinely paginated. |

All five LeetCode-touching read paths (`progress`, `recent-submissions`, `problems`, and the daily
challenge) are cached — Caffeine for the live passthrough calls, the database itself for the daily
challenge — so this app never hammers LeetCode's own rate-limited endpoint on repeated requests.

### Architecture & tech stack
- **Java 25**, **Spring Boot 4.2** (Spring Framework 7.1)
- **Spring MVC** (servlet, not reactive) — `spring-webflux` is pulled in only for the `WebClient`
  class the LeetCode GraphQL client is built on, not to make the app itself reactive
- **spring-boot-starter-graphql**, used purely as a GraphQL *client* (`HttpGraphQlClient`) to call
  LeetCode's endpoint — this app exposes REST, never GraphQL, to its own callers
- **Spring Data JPA** + **MySQL 8.4** (via Docker Compose) for the daily `Challenge` cache and user/history data
- **Spring Security** with stateless JWT auth (`io.jsonwebtoken`/jjwt), no sessions
- **Spring HATEOAS** for every response shape
- **Spring Cache** + **Caffeine** for the LeetCode-passthrough endpoints (5-minute TTL)
- **Spring Retry** on the LeetCode client (backoff on a transient 429/5xx)
- **Spring Boot Actuator** for `/actuator/health`
- **springdoc-openapi** for the generated OpenAPI spec and Swagger UI
- **RFC 7807** (`application/problem+json`, via Spring's `ProblemDetail`) for every error response
- **JUnit 5**, **Mockito**, **AssertJ**, **Testcontainers** (a real MySQL container, not an
  in-memory stand-in), **WireMock** (stubs LeetCode's real endpoint in the regular test suite —
  one dedicated, opt-in test actually hits the live `leetcode.com/graphql`)
- **JaCoCo** coverage gate: `mvn verify` fails if any package's line coverage drops below 80%

### Project structure
```
src/main/java/dev/saberlabs/give_me_the_code/
├── client/      # LeetCodeClient + its real GraphQL implementation, raw LeetCode response DTOs
├── config/      # Security, caching, async/scheduling, OpenAPI, LeetCode client wiring
├── controller/  # One sub-package per feature area (auth, challenge, history, user, leetcode,
│                #  common) — each with its controller(s), request/response DTOs, and HATEOAS
│                #  assemblers; GlobalExceptionHandler lives in controller/common
├── model/       # JPA entities (Challenge, User, UserHistory) and the Difficulty enum
├── repository/  # Spring Data JPA repositories
├── security/    # JWT issuing/validation, the authentication filter and entry point
└── service/     # Business logic, one service per feature area, plus the custom exceptions
                 #  GlobalExceptionHandler maps to the right HTTP status
```

### Error handling
Every error response is a standard **RFC 7807** `application/problem+json` body — `detail`,
`instance`, `status`, `title`, plus a `timestamp` extension member — with the HTTP status that
actually matches the problem, not a blanket 500 for anything unexpected:

| Status | When |
|---|---|
| 400 | Bad request body, an invalid query param/path variable value, a missing required param |
| 401 | Missing or invalid bearer token |
| 404 | A referenced challenge, user, or LeetCode username doesn't exist |
| 405 | A real endpoint, wrong HTTP method |
| 409 | Username/email already taken, or a LeetCode username already linked to another account |
| 415 | An unsupported `Content-Type` |

This includes unauthenticated requests themselves (a plain 401 with no body would otherwise be the
one inconsistent response in the whole API) and every case caught while building the app, not an
assumption about what *should* happen — see `GlobalExceptionHandler` and its tests.

### A note on LeetCode account linking
LeetCode has no official, public account-linking or OAuth API. Because of that, **this app cannot
verify that a `leetcodeUsername` you link via `PATCH /api/me/leetcode-username` actually belongs to
you** — any user of this app can claim any real, public LeetCode username on good faith. What this
app *does* enforce is that the same `leetcodeUsername` can never be linked to two different
accounts of this app at once (a second account trying to claim an already-linked one gets a `409
Conflict`) — otherwise two different users could each take credit for the same real LeetCode
account's solved problems when a recorded attempt is cross-checked against it.

### Design notes worth knowing
A few decisions that aren't obvious from the endpoint list alone, for anyone reviewing the code:
- **HATEOAS, not bare JSON**: every resource links to what you can do next (e.g. a challenge links
  to `record-attempt`; a profile with no linked LeetCode username links to where to add one instead
  of just leaving a field `null`).
- **Two different "paginated"**: `GET /api/history/me` and `GET /api/leetcode/problems` are backed
  by a real `Page` (a genuine total count to page against). `GET /api/leetcode/users/{u}/recent-submissions`
  is a `CollectionModel`, not a `PagedModel` — LeetCode's own API only takes a limit, with no offset
  or total count, so faking pagination metadata there would just be inventing numbers.
- **`CompletableFuture` + Spring Security**: `GET /api/challenges/daily` can fall back to an async
  LeetCode call on a cache miss. Spring Security's own async-context bridging only covers
  `Callable`-based async, not `CompletableFuture` — without an explicit fix in the JWT filter, that
  async dispatch would silently run unauthenticated.
- **Sorting reuses Spring Data's own `?sort=`** on the problem catalog instead of inventing a
  custom query param, mapped onto LeetCode's own `orderBy`/`sortOrder`.
- **Config, not scattered `@Value`**: JWT settings are bound into a validated
  `@ConfigurationProperties` record, so a misconfigured secret fails fast at startup with a clear
  message instead of failing deep inside key-decoding logic.

## Installation

### Prerequisites
- Java 25
- Docker (for the MySQL database)

### 1. Start the database
```bash
docker compose up -d
```

### 2. Set a JWT secret
`security.jwt.secret` must be a base64-encoded value that decodes to **at least 32 bytes** (HS256's
minimum key size) — there is no built-in default. Set it via the `JWT_SECRET` environment variable:

PowerShell:
```powershell
$env:JWT_SECRET = [Convert]::ToBase64String((1..48 | ForEach-Object { Get-Random -Maximum 256 }))
```
bash:
```bash
export JWT_SECRET=$(openssl rand -base64 48)
```

### 3. Build and test
```bash
./mvnw clean verify
```
Runs the full suite (unit + integration) against a real Testcontainers MySQL instance, plus the
80%-per-package JaCoCo coverage gate. One test — a live smoke test against the real
`leetcode.com/graphql` — is skipped unless `RUN_LIVE_LEETCODE_TESTS=true` is set, so the regular
suite never depends on live internet access or risks getting rate-limited by the real service.

## Usage

### Run the app
```bash
./mvnw spring-boot:run
```
The API is now at `http://localhost:8080`.

### Try it
Register (`leetcodeUsername` is optional, can be added later):
```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username":"alice","password":"hunter2222","email":"alice@example.com","leetcodeUsername":null}'
```
Use the returned token as a Bearer token on everything else:
```bash
curl http://localhost:8080/api/challenges/daily -H "Authorization: Bearer <token>"
```

### API reference
Once the app is running, it documents itself:
- **Swagger UI**: [`http://localhost:8080/swagger-ui.html`](http://localhost:8080/swagger-ui.html) — interactive, try-it-out docs, grouped by feature area. Public, no token needed to *view* it; the data behind it still requires one.
- **Raw OpenAPI spec**: [`http://localhost:8080/v3/api-docs`](http://localhost:8080/v3/api-docs)
- **Health check**: [`http://localhost:8080/actuator/health`](http://localhost:8080/actuator/health) — the one endpoint besides `/api/auth/**` that stays public, for load balancers/containers that can't carry a bearer token.

For a reviewer who'd rather not run the app locally first:
- **Public Postman collection**: <https://www.postman.com/saberlabs-team/give-me-the-code/collection/at3frjw/give-me-the-code> — every endpoint, with example requests and a dedicated folder of deliberately-provoked error cases (bad input, missing auth, an unknown resource, a missing precondition, a LeetCode username already claimed by another account), each asserting the exact status code it returns.
- **Hosted API documentation**: <https://saberlabs-team.docs.buildwithfern.com/api-reference/give-me-the-code-project>

The same Postman collection also ships in this repo at [`postman/give-me-the-code.postman_collection.json`](postman/give-me-the-code.postman_collection.json), ready to import directly.

Against a locally running instance, the fastest way to exercise the whole API is Postman's own
**"Run collection"** button (the Collection Runner): open the collection, click **Run**, and it
executes every request top to bottom with no manual steps in between. Register and Login
auto-capture the bearer token into a collection variable, Get Daily Challenge auto-captures the
challenge id, and the Error Handling Examples folder provisions its own throwaway accounts where
needed — so a full run exercises every endpoint and every documented status code unattended.

### The Core Team


<span><i>Made at <a href='https://qwasar.io'>Qwasar SV -- Software Engineering School</a></i></span>
<span><img alt='Qwasar SV -- Software Engineering School's Logo' src='https://storage.googleapis.com/qwasar-public/qwasar-logo_50x50.png' width='20px' /></span>
