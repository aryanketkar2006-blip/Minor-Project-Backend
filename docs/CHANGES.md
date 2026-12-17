# Release notes – profile, conversations, chat persistence, search, saved schemes

## What was added

| Feature | Endpoint(s) |
|---|---|
| Profile (auto-created from the JWT) | `GET /api/profile`, `PUT /api/profile` |
| Conversations | `GET/POST /api/conversations`, `GET/DELETE /api/conversations/{convId}`, `GET /api/conversations/{id}/messages` |
| Chat persistence (question + answer + citations stored) | `POST /api/chat` (now also returns `conversationId`) |
| `state` and `language` on chat, validated | `POST /api/chat` |
| Scheme search via RAG `/v1/search` | `POST /api/search` |
| Saved schemes (bookmarks) | `POST/GET /api/saved-schemes`, `DELETE /api/saved-schemes/{id}` |

Full contract: [`API.md`](API.md).

## Unchanged on purpose

- JWT verification: ES256, Supabase JWKS URL, issuer validation (`SecurityConfig#jwtDecoder` is byte-for-byte as before).
- `SessionCreationPolicy.STATELESS`, CSRF disabled, `OPTIONS` permitted, `/api/test` public, everything else authenticated.
- The RAG request/response contract for `/api/chat` (`answer`, `sources`, `grounded` are passed through untouched).
- Existing database columns and types. This release only **adds** nullable columns and new tables.
- Entities `UserProfile`; classes `RestClientConfig`, `RagChatHistoryMessage`, `TestController`, `ChatRequest`, and the three `RagService*Exception` types.

## Behaviour changes the frontend must know about

1. **`GET /api/conversations?userId=…` no longer exists.** It let any logged-in user read anyone's conversations. The owner is now always the token's user; the parameter is ignored.
2. **`GET /api/conversations/{id}/messages`** used to return raw JPA entities; it now returns message objects (`id, role, content, createdAt, grounded, sources`). Conversation objects are now `{id, title, lastMessage, lastUpdated}` / `{id, title, createdAt, lastUpdated, messages}`.
3. **`POST /api/chat`** gains an optional `conversationId` and `state`, and its response gains `conversationId`. Existing callers that ignore the new field keep working.
4. **Another user's (or a non-existent) conversation / saved scheme → `401`** with `error: "UNAUTHORIZED_RESOURCE_ACCESS"`. The frontend must not treat this particular 401 as "session expired".
5. Timestamps in responses are UTC instants (`…Z`).

## Design decisions worth reviewing

- **401 for ownership failures** follows the project specification. 404 is the conventional status; switching is one line in `GlobalExceptionHandler#handleAccessDenied`. Both "not yours" and "doesn't exist" return the identical response so IDs can't be probed.
- **Messages are saved after RAG answers, in one transaction** (not "save the question first"). A RAG failure therefore leaves nothing behind (no dangling question, no duplicate on retry), and no DB connection is held open during a RAG call that can take ~1 minute.
- **Server-side history:** with a `conversationId`, the backend sends RAG the last 6 stored messages (each trimmed to 4,000 chars) and ignores any client-sent `history`.
- **Ownership is enforced inside the query** (`findByIdAndUser_Id`), so another user's row is never loaded.
- **Profile e-mail edits:** because `user_profiles.email` is unique, a user could set their profile e-mail to someone else's address and block that person's first login. To prevent a lock-out, first login with an already-taken e-mail falls back to a placeholder (`<id>@no-email.invalid`). If you don't need e-mail editing, remove it from `UpdateProfileRequest`.
- **Search state filter:** `state` and `scheme_name` are forwarded to RAG `/v1/search` as specified, and the backend additionally drops results whose own `state` differs, in case RAG ignores the filter.
- **Eligibility endpoint (optional in the spec) was not added.** Eligibility questions already work through `/api/chat` with `state`/`scheme_name`, and a structured endpoint would send personal details (age, income, category) to an LLM without a settled contract.
- **Two small `SecurityConfig` additions:** allowed CORS origins come from `CORS_ALLOWED_ORIGINS` (default unchanged: `http://localhost:3000`), and Spring's internal `/error` dispatch is permitted so unhandled errors report their real status instead of a misleading 401.
- **`application.properties`:** every original setting is kept. The always-on `DEBUG` security logging (marked TEMPORARY in the file) now defaults to `INFO`; set `SECURITY_LOG_LEVEL=DEBUG` to bring it back. Added UTF-8 servlet encoding and `app.cors.allowed-origins`.
- **`pom.xml`:** only an H2 **test-scope** dependency was added (hermetic tests; not packaged).

## Database changes (applied automatically by `ddl-auto=update`)

- `conversations.last_message` (nullable)
- `chat_messages.grounded` (nullable)
- new table `chat_message_sources` (citations per assistant message)
- new table `saved_schemes` (unique on `user_id` + `scheme_key`)

## Verification status – read this

Built and checked in a sandbox that **cannot reach Maven Central**, so `mvn clean compile test` could **not** be run against the real Spring Boot 4.2 / Hibernate 7 / Spring Security 7 dependencies. What was verified instead:

- All 50 main classes (all except `SecurityConfig`, `RestClientConfig`, the application class) compile on **JDK 25** against faithful API stubs: no missing imports, no type or signature errors between the project's own classes.
- **123 behavioural checks** executed on the real service code with in-memory fakes: history building/ordering/capping, ownership denial *before* RAG is called, nothing stored on RAG failure, state post-filtering, validation, saved-scheme identity, Hindi/Marathi/Gujarati round-trip.
- **17 JUnit tests executed** (`TextUtilsTest`, `SupportedValuesTest`, `SavedSchemeTest`): all pass.
- All other test files parse cleanly (no syntax errors, and no unresolved reference to any project class); they depend on Spring test libraries and could only be syntax-checked, **not run**.

**Not verified here – please run on your machine:**

```bash
./mvnw clean compile test
```

If anything fails, the places most likely to need a one-line fix on Spring Boot 4.2 are listed below.

| Area | Where | What to check |
|---|---|---|
| Test imports | `support/AbstractApiTest` | `MockitoBean` (`org.springframework.test.context.bean.override.mockito`), `MockMvcBuilders`, `SecurityMockMvcConfigurers.springSecurity`, `com.jayway.jsonpath.JsonPath` all on the test classpath |
| JSON-path | controller tests | `json-path` must be available via the `*-test` starters |
| JPA mapping | `ChatMessage#sources` (`@ElementCollection` + `@OrderColumn`) | Table `chat_message_sources` is created; `GovAssistBackendApplicationTests` fails first if the mapping is invalid |
| H2 | `application-test.properties` | `TEXT` column definitions and `MODE=PostgreSQL` accepted |
| Real PostgreSQL | first run of the app | Tables/columns above are created; database encoding is `UTF8` (see README) |

## Still to confirm with the RAG team (Anuj)

1. Does `POST /v1/search` accept `state` and `scheme_name`, and is the response exactly `{"sources": [...]}`? (If RAG rejects an unknown field you will see `502 RAG_SERVICE_ERROR`; set `logging.level.com.govassist.backend.client=DEBUG` to see why.)
2. The allowed range of `top_k` (this backend enforces 1–20 and defaults to 5).
3. That every source returned by `/v1/search` carries a `state`.

## Manual checks after the tests pass

See the README section "Manual verification" for curl/Postman commands covering: profile create + update, conversation create + messages saved, saved-scheme save + list, search, chat with English and Hindi/Marathi/Gujarati plus `state`, and the cross-user 401 check with a second Supabase account.
