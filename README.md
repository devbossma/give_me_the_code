# Give Me The Code
***

## Task
Build a RESTful Spring Boot web service that tracks a user's attempts at LeetCode's daily coding
challenge: it consumes LeetCode's own (unofficial, community-reverse-engineered) GraphQL API
server-side, secures itself with JWT-based authentication, exposes HATEOAS-driven REST responses,
and records per-user challenge history (attempts, successes, failures).

## Description
- **Auth** (`/api/auth`): stateless JWT register/login. No sessions, no cookies.
- **Challenges** (`/api/challenges`): today's daily challenge, DB-cached (refreshed daily, with a
  startup warm-up) so the rate-limited LeetCode endpoint is only ever called on a genuine cache
  miss, never on every request.
- **History** (`/api/history`): record an attempt, list your own history (paginated), see your
  attempted/succeeded/failed stats.
- **Me** (`/api/me`): your own profile, linking a LeetCode username, and your real LeetCode
  progress.
- **LeetCode Users / LeetCode Problems** (`/api/leetcode/**`): public LeetCode profile data for
  *any* username (not just your own linked one), and LeetCode's full public problem catalog -
  filterable, sortable, and genuinely paginated. Cached (Caffeine, 5 min) since these are live
  calls to LeetCode's own API.

Every error response is a standard RFC 7807 `application/problem+json` body with the right HTTP
status - 400/401/404/405/409/415, not a blanket 500 for anything unexpected. Full interactive docs
at `/swagger-ui.html` once the app is running; the raw spec at `/v3/api-docs`. A ready-to-run
Postman collection covering the whole API (including the error cases) is in `postman/`.

### A note on LeetCode account linking
LeetCode has no official, public account-linking or OAuth API. Because of that, **this app cannot
verify that a `leetcodeUsername` you link via `PATCH /api/me/leetcode-username` actually belongs
to you** - any user of this app can claim any real, public LeetCode username on good faith. What
this app *does* enforce is that the same `leetcodeUsername` can never be linked to two different
accounts of this app at once (a second account trying to claim an already-linked one gets a
`409 Conflict`) - otherwise two different users could each take credit for the same real LeetCode
account's solved problems when a recorded attempt is cross-checked against it.

## Installation
1. `docker compose up -d` - starts the MySQL database this app connects to.
2. Set a `JWT_SECRET` environment variable: a base64-encoded value that decodes to at least 32
   bytes (HS256's minimum key size). For example, in PowerShell:
   ```powershell
   $env:JWT_SECRET = [Convert]::ToBase64String((1..48 | ForEach-Object { Get-Random -Maximum 256 }))
   ```
3. `./mvnw clean verify` - runs the full test suite (unit + integration, against a real
   Testcontainers MySQL instance) and the coverage gate.

## Usage
```
./mvnw spring-boot:run
```
The API is then available at `http://localhost:8080`. Start with `POST /api/auth/register`, use
the returned token as a `Bearer` token on everything else, and see `/swagger-ui.html` or the
Postman collection in `postman/` for every endpoint and example request.

### The Core Team


<span><i>Made at <a href='https://qwasar.io'>Qwasar SV -- Software Engineering School</a></i></span>
<span><img alt='Qwasar SV -- Software Engineering School's Logo' src='https://storage.googleapis.com/qwasar-public/qwasar-logo_50x50.png' width='20px' /></span>
