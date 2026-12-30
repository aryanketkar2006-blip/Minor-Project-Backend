# AI Government Services Assistant – Backend API

This is the contract between the Spring Boot backend and the Next.js frontend.
The backend is the only component that talks to the RAG service; the browser
never sees the RAG URL or the RAG API key.

- [Conventions](#conventions)
- [Allowed values](#allowed-values)
- [Errors](#errors)
- [Endpoints](#endpoints)
  - [`GET /api/test`](#get-apitest-public)
  - [Profile](#profile)
  - [Chat](#chat)
  - [Conversations](#conversations)
  - [Scheme search](#scheme-search)
  - [Scheme catalogue and recommendations](#scheme-catalogue-and-recommendations)
  - [Saved schemes](#saved-schemes)
- [Frontend checklist](#frontend-checklist)
- [Security model](#security-model)

---

## Conventions

| Topic | Rule |
|---|---|
| Base URL (local) | `http://localhost:8080` |
| Auth | Every endpoint except `GET /api/test` needs `Authorization: Bearer <Supabase access token>`. The backend verifies the token (ES256, Supabase JWKS, issuer check) and takes the user id from its `sub` claim. |
| Content type | JSON, UTF-8, in both directions. Hindi, Marathi and Gujarati text is stored and returned unchanged. |
| Who is the user? | **Always the token.** There is no `userId` in any URL, query string or body. If a client sends one anyway, it is ignored. |
| Field naming | Objects that mirror the RAG service keep its `snake_case` (`scheme_name`, `verified_on`, `top_k`). Resources owned by this backend use `camelCase` (`conversationId`, `schemeName`, `savedOn`, `lastUpdated`). Each field below is shown with its exact spelling. |
| Timestamps | ISO-8601 instants in UTC, e.g. `2026-12-16T18:30:12.345678Z`. |
| IDs | UUIDs. |
| CORS | Allowed origin comes from `CORS_ALLOWED_ORIGINS` (default `http://localhost:3000`). |
| Timeouts | The backend waits up to **150 s** for the RAG service (it can cold-start). Give `/api/chat` and `/api/search` a client timeout of **at least 160 s** and show a loading state. |

### The `source` object

Used in `/api/chat` answers, `/api/search` results and stored messages. It is passed through from
the RAG service unchanged.

```json
{
  "id": 1,
  "scheme_name": "Ladli Behna Yojana",
  "state": "Madhya Pradesh",
  "title": "Ladli Behna Yojana guidelines",
  "url": "https://example.gov.in/ladli.pdf",
  "page": 3,
  "verified_on": "2026-12-01",
  "snippet": "Monthly assistance for eligible women."
}
```

`id` is the citation number that appears in the answer text as `[1]`. It is only meaningful
inside one answer; **do not use it as a permanent scheme identifier** (see
[Saved schemes](#saved-schemes)). `state` can be `null`.

---

## Allowed values

### `state` (optional everywhere)

Exactly one of these, **case-sensitive**:

```
Madhya Pradesh
Gujarat
Maharashtra
Uttar Pradesh
Rajasthan
Chhattisgarh
Delhi
Haryana
Jharkhand
Uttarakhand
```

To search or chat across all states, **omit** `state`. Do not send `"All"` or `""`; anything else is
rejected with HTTP 400. Do not guess a state from the user's location.

### `language` (optional, `/api/chat` only)

Exactly one of `auto`, `en`, `hi`, `mr`, `gu` – **lowercase only** (`"HI"` is rejected).
If omitted, the RAG service uses `auto`.
Send `mr` explicitly when the user chose Marathi: Hindi and Marathi share a script, so automatic
detection cannot reliably tell them apart.

---

## Errors

Every error from this backend has the same JSON shape:

```json
{
  "timestamp": "2026-12-16T18:30:12.345Z",
  "status": 400,
  "error": "VALIDATION_ERROR",
  "message": "state: state must be exactly one of: Madhya Pradesh, Gujarat, ..."
}
```

Switch on `error` (stable), not on `message` (human-readable, may change).

| HTTP | `error` | When | What the UI should do |
|---|---|---|---|
| 400 | `VALIDATION_ERROR` | A field failed validation (bad `state`, `language`, `top_k`, length, URL, e-mail…). `message` lists `field: reason` pairs. | Fix the input; usually a programming error, not a user error. |
| 400 | `MALFORMED_REQUEST` | Body missing, not JSON, or a value has the wrong type (e.g. `conversationId` is not a UUID). | Programming error. |
| 400 | `BAD_REQUEST` | Other invalid input (e.g. `PUT /api/profile` with no fields, bad UUID in a path). | |
| 401 | *(no JSON body)* | Missing, expired or invalid token. Sent by Spring Security with a `WWW-Authenticate` header. | Refresh the Supabase session; if that fails, go to the login page. |
| 401 | `INVALID_TOKEN` | Token is valid but its `sub` is not a UUID. | Log out and in again. |
| 401 | `UNAUTHORIZED_RESOURCE_ACCESS` | The conversation / saved scheme **does not exist or is not yours** (deliberately indistinguishable). | Treat as "not found": remove it from the UI. **Do not** log the user out on this error. |
| 409 | `CONFLICT` | E-mail already used by another profile; or two identical writes raced. | Tell the user / retry. |
| 502 | `RAG_SERVICE_ERROR` | The RAG service replied with an error or an unreadable response. | "Something went wrong, please try again." |
| 503 | `RAG_SERVICE_UNAVAILABLE` | RAG service unreachable, timed out, or answered 503/429. | "The assistant is busy, please try again in a moment." |
| 503 | `RAG_SERVICE_NOT_CONFIGURED` | The backend has no RAG API key. | Operator problem; show a generic error. |

---

## Endpoints

### `GET /api/test` (public)

Health check. No token needed.

`200 OK` → `Government Services Assistant Backend is running!` (plain text)

---

### Profile

The profile row is created automatically the first time a user calls any authenticated endpoint
(from the token's `sub`, `email` and `user_metadata.full_name`). A token without an e-mail gets the
placeholder `<user-id>@no-email.invalid`. Later requests never overwrite values the user edited.
Passwords stay in Supabase Auth; this profile only holds a display name and contact e-mail.

#### `GET /api/profile`

`200 OK`

```json
{ "id": "6f0c…", "name": "Asha Verma", "email": "asha@example.com" }
```

`name` can be `null`.

#### `PUT /api/profile`

Update your own profile. Send `name`, `email`, or both (at least one). Other properties (such as an
`id`) are ignored.

```json
{ "name": "Asha Verma", "email": "asha@example.com" }
```

| Field | Rules |
|---|---|
| `name` | optional, 1–100 characters after trimming |
| `email` | optional, valid address, ≤ 254 characters; stored lower-case; must not belong to another profile |

`200 OK` → the updated profile (same shape as `GET`).
`400` invalid / empty body · `409 CONFLICT` e-mail already in use.

> This changes the e-mail stored in the app database only. The Supabase login e-mail is unchanged;
> change that through Supabase Auth.

---

### Chat

#### `POST /api/chat`

Asks the RAG service a question **and stores the exchange** in the caller's conversation history.

Request:

```json
{
  "question": "What is Ladli Behna Yojana?",
  "state": "Madhya Pradesh",
  "language": "en",
  "scheme_name": null,
  "conversationId": null,
  "history": []
}
```

| Field | Required | Rules |
|---|---|---|
| `question` | yes | 2–1000 characters |
| `state` | no | one of the [ten states](#state-optional-everywhere); omit for all states |
| `language` | no | `auto`, `en`, `hi`, `mr`, `gu`; omit for `auto` |
| `scheme_name` | no | ≤ 200 characters. Restricts the answer to one scheme. |
| `conversationId` | no | UUID of **your own** existing conversation to continue. Omit to start a new one. |
| `history` | no | Only used when `conversationId` is **omitted** (stateless use). ≤ 50 items `{ "role": "user"\|"assistant", "content": "≤4000 chars" }`. |

How history works:

- **With `conversationId`** the backend builds the history itself from the stored messages (the last
  6, which is all the RAG service uses) and **ignores any `history` you send**. The frontend only
  needs to remember the `conversationId`.
- **Without `conversationId`** a new conversation is created, titled after the question, and
  `history` (if any) is passed to RAG exactly as before. This keeps older frontend code working.

Response `200 OK`:

```json
{
  "answer": "Ladli Behna pays Rs 1250 per month [1].",
  "sources": [ { "id": 1, "scheme_name": "Ladli Behna Yojana", "state": "Madhya Pradesh", "title": "…", "url": "…", "page": 3, "verified_on": "2026-12-01", "snippet": "…" } ],
  "grounded": true,
  "conversationId": "b1c2…"
}
```

`answer`, `sources` and `grounded` are exactly what the RAG service returned. `conversationId` is
new: store it and send it with the next question.

**`grounded: false`** (with `sources: []`) means RAG found no verified answer. Show it as
*"No verified information was found"* – never as official guidance. Never invent citations.

What is stored: your question and the answer, in **one transaction, after** RAG has answered. If RAG
fails, the call returns 502/503 and **nothing is stored**, so a retry cannot leave a duplicate or an
unanswered question behind. The assistant message keeps its `grounded` flag and its `sources` (with
`state`), so old answers still show their citations when the conversation is reopened.

Errors: `400` validation · `401 UNAUTHORIZED_RESOURCE_ACCESS` (`conversationId` is not yours or does
not exist; RAG is **not** called) · `502` / `503` RAG problems.

---

### Conversations

All conversation endpoints only ever see the caller's own conversations.

> **Breaking change:** `GET /api/conversations` used to take `?userId=`. That parameter is gone (it
> allowed reading other people's conversations). Sending it has no effect.

#### `GET /api/conversations`

Optional query: `limit` (default 50, max 200). Most recently updated first.

```json
[
  {
    "id": "b1c2…",
    "title": "What is Ladli Behna Yojana?",
    "lastMessage": "Ladli Behna pays Rs 1250 per month [1].",
    "lastUpdated": "2026-12-16T18:30:12.345678Z"
  }
]
```

`lastMessage` is a one-line preview of at most 200 characters; `null` for an empty conversation.

#### `POST /api/conversations`

Creates an empty conversation. Body is optional.

```json
{ "title": "Farmer schemes" }
```

`title`: ≤ 200 characters; blank or missing becomes `"New conversation"`.
`201 Created` with a `Location` header and the summary object above.

You do **not** have to call this before chatting: `POST /api/chat` without a `conversationId` creates
a conversation for you.

#### `GET /api/conversations/{convId}`

```json
{
  "id": "b1c2…",
  "title": "What is Ladli Behna Yojana?",
  "createdAt": "2026-12-16T18:30:10.000000Z",
  "lastUpdated": "2026-12-16T18:30:12.345678Z",
  "messages": [
    { "id": "…", "role": "user", "content": "What is Ladli Behna Yojana?",
      "createdAt": "…", "grounded": null, "sources": [] },
    { "id": "…", "role": "assistant", "content": "Ladli Behna pays Rs 1250 per month [1].",
      "createdAt": "…", "grounded": true,
      "sources": [ { "id": 1, "scheme_name": "Ladli Behna Yojana", "state": "Madhya Pradesh", "…": "…" } ] }
  ]
}
```

Messages are oldest first. `grounded` and `sources` are only meaningful for `assistant` messages.
`401 UNAUTHORIZED_RESOURCE_ACCESS` if it is not yours / does not exist.

`GET /api/conversations/{convId}/messages` returns just the `messages` array.

#### `DELETE /api/conversations/{convId}`

Deletes the conversation and all its messages. `204 No Content`.
`401 UNAUTHORIZED_RESOURCE_ACCESS` if it is not yours / does not exist.

---

### Scheme search

#### `POST /api/search`

Finds matching scheme sources without generating an answer (calls the RAG service's `/v1/search`).

```json
{ "query": "income support for farmers", "state": "Gujarat", "scheme_name": null, "top_k": 5 }
```

| Field | Required | Rules |
|---|---|---|
| `query` | yes | 2–1000 characters |
| `state` | no | one of the [ten states](#state-optional-everywhere); omit for all states |
| `scheme_name` | no | ≤ 200 characters |
| `top_k` | no | 1–20, default 5 |

Response `200 OK` – **a bare JSON array** of [source objects](#the-source-object) (possibly empty):

```json
[ { "id": 1, "scheme_name": "Kisan Suryodaya Yojana", "state": "Gujarat", "title": "…", "url": "…", "page": 1, "verified_on": "2026-12-01", "snippet": "…" } ]
```

If a `state` was requested, sources whose own `state` is a *different* state are removed, even if the
RAG service did not filter them. Sources with no `state` of their own are kept.

---

### Scheme catalogue and recommendations

All four need the Bearer token. Apart from `/api/filters`, the RAG JSON is returned unchanged,
including fields not listed here. Take filter values from `/api/filters`. Allow at least 160 s and show a loading state.

#### `GET /api/filters`

`200 OK` → `{ "states": [{ "state": "…", "schemes": 10 }], "categories": [], "govt_types": [], "employments": [] }`

#### `GET /api/schemes`

Optional query parameters: `state`, `q`, `govt_type`, `category`, `employment`, `gender`,
`max_income`. Blank and unlisted parameters are not forwarded. URL-encode values
(`category=Women%20%26%20Child`). No pagination parameters are forwarded.

`200 OK` → `{ "total": …, "schemes": [ … ] }`. Each scheme has `id`, `scheme_name`, `state`, `title`,
`url`, `verified_on` (may be `null`), `benefit`, `summary`, `govt_type`, `category`, `employment`.

#### `GET /api/schemes/{id}`

Use the `id` from the list exactly as received. `200 OK` → the RAG detail object (for example
`sections`, `full_text`). Its exact structure is defined by the RAG service's documentation.
An unknown id currently gives `502 RAG_SERVICE_ERROR`, like other upstream errors.

#### `POST /api/recommend`

The body must be a JSON object and is forwarded unchanged:

```json
{ "state": "Madhya Pradesh", "gender": "Female", "age": 28, "annual_income": 150000,
  "category": "OBC", "marital_status": "Married", "disability": false,
  "occupation": "Farmer", "widow": false }
```

The RAG service validates the values (a rejected body gives `502 RAG_SERVICE_ERROR`). `200 OK` → the
RAG result, including `why` and `match`. Show these as **possible matches**, not as final eligibility.

---

### Saved schemes

A bookmark list per user. Sources are identified by **scheme name + state** (case and extra spaces
ignored), not by the citation `id`.

#### `POST /api/saved-schemes`

```json
{
  "schemeName": "Ladli Behna Yojana",
  "state": "Madhya Pradesh",
  "title": "Ladli Behna Yojana guidelines",
  "url": "https://example.gov.in/ladli.pdf",
  "snippet": "Monthly assistance for eligible women."
}
```

The spelling `scheme_name` is accepted too, so you can post a source card's fields directly.

| Field | Required | Rules |
|---|---|---|
| `schemeName` | yes | ≤ 255 characters |
| `state` | no | one of the ten states |
| `title` | no | ≤ 500 characters |
| `url` | no | must start with `http://` or `https://`; ≤ 2048 characters |
| `snippet` | no | ≤ 5000 characters |

Response (the bookmark):

```json
{
  "id": "9a8b…",
  "schemeName": "Ladli Behna Yojana",
  "state": "Madhya Pradesh",
  "title": "Ladli Behna Yojana guidelines",
  "url": "https://example.gov.in/ladli.pdf",
  "snippet": "Monthly assistance for eligible women.",
  "savedOn": "2026-12-16T18:35:00.123456Z"
}
```

`201 Created` for a new bookmark. **Saving the same scheme again is idempotent**: you get the
existing bookmark back with `200 OK`, so a double-click does no harm.

#### `GET /api/saved-schemes`

Optional query: `limit` (default 100, max 200). Newest first. Returns an array of the objects above.

#### `DELETE /api/saved-schemes/{id}`

`204 No Content`. `401 UNAUTHORIZED_RESOURCE_ACCESS` if it is not yours / does not exist.

---

## Frontend checklist

1. Send `Authorization: Bearer <access_token>` on every call except `/api/test`.
2. Remember `conversationId` from the first `/api/chat` reply and send it with follow-up questions.
   Do not resend the history yourself.
3. Send `state` only when the user picked one of the ten; otherwise omit it.
4. Send `language` as lowercase `auto|en|hi|mr|gu`; send `mr` explicitly for Marathi.
5. Render `[n]` citations from `sources[].id`; show `sources[].state` next to each source.
6. Treat `grounded: false` as "no verified information", not as an answer to trust.
7. A `401` **with** `error: "UNAUTHORIZED_RESOURCE_ACCESS"` means "not found / not yours" – don't log
   the user out. A `401` **without** that body means the session is invalid.
8. Allow ≥ 160 s for `/api/chat` and `/api/search`.

## Security model

- Identity comes only from the verified token; ownership is checked **inside the database query**
  (`... where id = ? and user_id = ?`), so another user's row is never even loaded.
- "Not yours" and "does not exist" are answered identically, so IDs cannot be probed.
- The RAG API key lives only in the backend's `RAG_API_KEY` environment variable and is sent as
  `X-API-Key`. It is never returned, logged, or placed in browser code.
- Saved-scheme URLs are restricted to `http(s)` so a stored link can never be a `javascript:` URL.
- Sessions are stateless (no cookies); CSRF protection is off because no cookie authenticates a request.
