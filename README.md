# gov-assist-backend

Spring Boot backend for the **AI Government Services Assistant**. It authenticates users with
Supabase JWTs, forwards questions to the RAG service, and stores profiles, conversations and saved
schemes in PostgreSQL.

- **API reference for the frontend:** [`docs/API.md`](docs/API.md)
- Java 25 · Spring Boot 4.2.0 · Maven · PostgreSQL · Supabase Auth (ES256 / JWKS)

## Configuration

All secrets come from environment variables. Nothing secret is committed.
See [`.env.example`](.env.example) for the full list with placeholders.

| Variable | Required | Purpose |
|---|---|---|
| `DB_PASSWORD` | yes | Password of the local PostgreSQL user `postgres` (database `gov_assist_db`) |
| `RAG_API_KEY` | yes (for chat/search) | Secret shared with the RAG team; sent as `X-API-Key`. Without it the backend answers 503 `RAG_SERVICE_NOT_CONFIGURED` |
| `RAG_API_BASE_URL` | no | Defaults to `https://mp-scheme-rag.onrender.com` |
| `CORS_ALLOWED_ORIGINS` | no | Comma-separated frontend origins. Defaults to `http://localhost:3000` |
| `SECURITY_LOG_LEVEL` | no | Set to `DEBUG` to diagnose 401s. Defaults to `INFO` |

The JWT issuer and JWKS URL (Supabase project) are constants in `config/SecurityConfig.java`.
Spring Boot does **not** read a `.env` file by itself: set the variables in your shell or in the
IntelliJ *Run Configuration → Environment variables*.

## Run

```bash
# Windows (cmd / PowerShell)
set DB_PASSWORD=...            # or $env:DB_PASSWORD="..." in PowerShell
set RAG_API_KEY=...
mvnw.cmd spring-boot:run

# macOS / Linux / Git Bash
export DB_PASSWORD=... RAG_API_KEY=...
./mvnw spring-boot:run
```

PostgreSQL must be running with an empty database `gov_assist_db`. Hibernate (`ddl-auto=update`)
creates and extends the tables on startup. This release only **adds** things to an existing
database: new nullable columns `conversations.last_message` and `chat_messages.grounded`, and the new
tables `chat_message_sources` and `saved_schemes`.

### One-time database check: UTF-8

Hindi / Marathi / Gujarati text needs a UTF-8 database. In `psql`:

```sql
SELECT datname, pg_encoding_to_char(encoding) AS encoding
FROM pg_database WHERE datname = 'gov_assist_db';   -- must say UTF8
```

If it says anything else (for example `WIN1252` or `SQL_ASCII`), recreate the database with
`CREATE DATABASE gov_assist_db ENCODING 'UTF8' TEMPLATE template0;` (on Windows you may also need
`LC_COLLATE`/`LC_CTYPE` set to a UTF-8-capable locale).

## Test

```bash
./mvnw clean test        # Windows: mvnw.cmd clean test
```

The tests are hermetic: they use an in-memory H2 database (`@ActiveProfiles("test")`) and a mocked
RAG client, so they need **no** PostgreSQL, no environment variables and no network.

| Area | Test class |
|---|---|
| Public `/api/test`, 401 without/with bad token on every protected route, CORS, stateless | `security/SecurityIntegrationTest` |
| Profile create/update, e-mail conflicts, token decides identity | `controller/ProfileControllerTest` |
| Conversation CRUD, cross-user access (401), old `?userId=` hole closed | `controller/ConversationControllerTest` |
| Chat persistence, history, `state`/`language` validation, ownership, RAG failures, **Hindi/Marathi/Gujarati round-trip** | `controller/ChatControllerTest` |
| Saved schemes CRUD, dedupe, URL safety, cross-user access | `controller/SavedSchemeControllerTest` |
| `/api/search` shape, `top_k`, state filter, errors | `controller/SearchControllerTest` |
| Exact HTTP contract with the RAG service and error mapping | `client/RagClientTest` |
| Service logic, validation rules, utilities | `service/RagServiceTest`, `dto/*Test`, `util/TextUtilsTest`, `entity/SavedSchemeTest` |

## Manual verification (Postman or curl)

You need a Supabase access token for a real user (the `access_token` from a Supabase sign-in).

```bash
export TOKEN="<paste access_token>"
BASE=http://localhost:8080
H_AUTH="Authorization: Bearer $TOKEN"
H_JSON="Content-Type: application/json"

curl $BASE/api/test                                   # 200, no token needed
curl -i $BASE/api/profile                             # 401 (no token)
curl -H "$H_AUTH" $BASE/api/profile                   # creates + returns your profile
curl -X PUT -H "$H_AUTH" -H "$H_JSON" -d '{"name":"Asha Verma"}' $BASE/api/profile

# Chat (new conversation) – note the conversationId in the reply
curl -X POST -H "$H_AUTH" -H "$H_JSON" $BASE/api/chat \
  -d '{"question":"What is Ladli Behna Yojana?","state":"Madhya Pradesh","language":"en"}'

# Follow-up in the same conversation
curl -X POST -H "$H_AUTH" -H "$H_JSON" $BASE/api/chat \
  -d '{"question":"Who is eligible?","state":"Madhya Pradesh","conversationId":"<id from above>"}'

curl -H "$H_AUTH" $BASE/api/conversations
curl -H "$H_AUTH" $BASE/api/conversations/<id>

# Scheme search and bookmarks
curl -X POST -H "$H_AUTH" -H "$H_JSON" $BASE/api/search \
  -d '{"query":"income support for farmers","state":"Gujarat","top_k":5}'
curl -X POST -H "$H_AUTH" -H "$H_JSON" $BASE/api/saved-schemes \
  -d '{"schemeName":"Ladli Behna Yojana","state":"Madhya Pradesh"}'
curl -H "$H_AUTH" $BASE/api/saved-schemes

# Should be 400 with a clear message:
curl -i -X POST -H "$H_AUTH" -H "$H_JSON" $BASE/api/chat -d '{"question":"hello there","state":"Delhi"}'
```

**Indian-language text on Windows:** `cmd` and PowerShell often mangle non-ASCII text typed inside a
command. Put the JSON in a UTF-8 file and send it with `curl --data-binary @question.json`, or use
Postman (Body → raw → JSON). Check the result with `GET /api/conversations/<id>`: the stored Hindi
must look identical to what you sent.

**Cross-user check:** sign in as a second Supabase user, take that token, and request the first user's
`/api/conversations/<id>` or `DELETE /api/saved-schemes/<id>`. The expected answer is
`401 UNAUTHORIZED_RESOURCE_ACCESS`, and the first user's data is untouched.

## Project layout

```
src/main/java/com/govassist/backend
├── config/      SecurityConfig (ES256 JWT, CORS, stateless), RestClientConfig (RAG HTTP client + timeouts)
├── client/      RagClient – server-to-server calls to the RAG service (/v1/chat, /v1/search)
├── controller/  Chat, Conversation, ChatMessage, Profile, SavedScheme, Search, Test
├── service/     RagService, ChatService, ChatMessageService, ConversationService, SavedSchemeService, UserProfileService
├── repository/  Spring Data JPA repositories (ownership-enforcing lookups: findByIdAndUser_Id)
├── entity/      UserProfile, Conversation, ChatMessage, ChatMessageSource, SavedScheme
├── dto/         Request/response objects, SupportedStates, SupportedLanguages
├── exception/   GlobalExceptionHandler + exception types
└── util/        TextUtils, TimeUtils
```

## Design notes

- **Ownership checks happen in the query**, not after loading the row. Another user's data is never
  read, and "not yours" looks exactly like "does not exist".
- **Ownership failures return 401** (`UNAUTHORIZED_RESOURCE_ACCESS`), as the project specification
  asks. 404 would be the more conventional status; it is a one-line change in
  `GlobalExceptionHandler#handleAccessDenied`.
- **No database transaction is open while waiting for RAG.** The question and answer are saved
  together in one short transaction after RAG answers, so a RAG failure leaves nothing half-saved.
- **Source citations are stored with each assistant message**, so reopened conversations still show
  their sources and `state`.
