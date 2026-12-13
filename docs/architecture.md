# Architecture

## Overview
```
Streamlit (Python)  ──REST/JSON, Bearer token──►  Spring Boot (Java)  ──JPA──►  MySQL
 views/*.py → api/client.py                       controller → service → repository
```
* **Streamlit** only draws screens and calls `api/client.py`. It holds no business rules and no database access.
* **Spring Boot** owns everything that must be trustworthy: authentication, role checks, data ownership, validation.
* **MySQL** stores data; schema is in `database/schema.sql`.

## Request flow (example: "save a mood")
1. Streamlit form → `ApiClient.add_mood()` → `POST /api/moods` with `Authorization: Bearer <token>`.
2. `TokenAuthFilter` hashes the token, finds a non-expired session whose user is ACTIVE, and marks the request as
   authenticated (user id + role).
3. `SecurityConfig` rules allow the URL for authenticated users.
4. `MoodController` validates the JSON (`@Valid`) and passes the **authenticated user's id** to `MoodService`.
5. `MoodService` saves a `MoodEntry` with that `userId`. The client never chooses the owner.

## Authentication and sessions
* Passwords: BCrypt (`BCryptPasswordEncoder`). Never stored or returned in plaintext.
* Login returns a random 256-bit token. The database stores only its **SHA-256 hash** (`auth_sessions`).
  Logout, password change and account suspension delete sessions, so tokens stop working immediately.
* Tokens expire after `mwus.session.hours` (default 12).
* Why not JWT? Opaque server-side tokens are simpler to understand and can be revoked instantly. For a larger system
  you could switch to a vetted JWT library.
* CSRF protection is disabled because the API uses a header token, not cookies. If you ever move to cookie sessions,
  re-enable it.

## Authorization
| Rule | Where enforced |
|---|---|
| `/api/auth/register`, `/api/auth/login` public | `SecurityConfig` |
| `/api/admin/**` requires `ROLE_ADMIN` | `SecurityConfig` (server side; the Streamlit menu is only cosmetic) |
| Everything else requires login | `SecurityConfig` |
| Users see only their own moods/journals/reflections | Every repository call includes the user id (`findByIdAndUserId`); someone else's id gives **404** |
| Public registration can only create students | `AuthService.register` sets role = STUDENT |
| Admins never read private content | `AdminService` has no method that returns journal/mood content: counts only |

## Privacy decisions
* Admin statistics are counts only. There is no admin endpoint for journals, moods or reflections.
* Peer posts/replies expose only the alias and a `mine` flag, never user id, name or email (tested).
* Moderators can see the author's `userId` on posts (needed to handle abuse). This is disclosed in the privacy
  notice shown on the login page, Peer Support and Profile.
* Streamlit displays user-written text with escaped Markdown (`ui.show_text`) so users cannot inject links/images.
* The reflection assistant runs locally. Journals are never read by it. Only text typed into the Reflection page is
  processed and saved (privately).

## Reflection assistant and adding Gemini later
`ReflectionEngine` is an interface; `RuleBasedReflectionEngine` is the only implementation. To add Gemini:
1. Create `GeminiReflectionEngine implements ReflectionEngine` that calls the API using a key from an
   **environment variable** (never in Git).
2. Select it with a property (e.g. `@ConditionalOnProperty("mwus.ai.provider=gemini")`) and keep the rule-based
   engine as fallback.
3. Require **explicit, informed user consent** (a stored consent flag + UI toggle and a disclosure of what is sent)
   before any text leaves the server; keep the crisis-keyword check running locally *before* any external call.
4. Keep the system prompt rules: no diagnosis, no medication advice, no claim to replace professionals.

## Design choices (for a beginner)
* Entities store foreign keys as plain `Long` ids (e.g. `userId`) instead of JPA `@ManyToOne` objects. That is
  simpler to learn; real foreign keys still exist in MySQL (`schema.sql`).
* DTOs are Java `record`s, a compact way to define immutable request/response objects.
* The list of posts runs one extra count query per post (N+1). Fine at student-project scale; optimise later.
