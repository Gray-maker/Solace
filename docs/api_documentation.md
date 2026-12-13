# REST API

Base URL `http://localhost:8080`. Send JSON. After login add the header `Authorization: Bearer <token>`.
Errors look like `{"status":400,"message":"...","errors":{"field":"problem"}}` (`errors` only for validation).

Status codes: 200/201/204 success · 400 invalid input · 401 not logged in / bad credentials · 403 not allowed
(role or suspended) · 404 not found (also returned for other users' private items) · 409 conflict (duplicate).

## Auth
| Method & path | Auth | Body → Result |
|---|---|---|
| POST `/api/auth/register` | public | `{fullName,email,password,confirmPassword}` → 201 user |
| POST `/api/auth/login` | public | `{email,password}` → `{token,expiresAt,user}` |
| POST `/api/auth/logout` | user | → 204 (token revoked) |
| GET `/api/auth/me` | user | → current user |

Password rules: 8–72 characters, at least one letter and one digit.

## Profile
| GET `/api/profile` | user | own profile |
|---|---|---|
| PUT `/api/profile` | user | `{fullName, anonymousAlias}` (alias: 3–30 of `A-Za-z0-9_-`, unique) |
| PUT `/api/profile/password` | user | `{currentPassword,newPassword,confirmPassword}` → 204, all sessions revoked |

## Moods (own data only)
| POST `/api/moods` | `{mood, description?, recordedAt?}` mood ∈ VERY_HAPPY, HAPPY, NEUTRAL, SAD, ANXIOUS, STRESSED, ANGRY, TIRED |
|---|---|
| GET `/api/moods` | newest first |
| DELETE `/api/moods/{id}` | 204 / 404 |

## Journal (own data only)
| GET `/api/journal/prompts` | list of reflective prompts |
|---|---|
| POST `/api/journal` · GET `/api/journal` · GET/PUT/DELETE `/api/journal/{id}` | `{title, content}` |

## Reflection assistant
| GET `/api/reflection/prompt` | `{prompt}` |
|---|---|
| POST `/api/reflection` | `{userResponse, prompt?}` → `{assistantResponse, supportAlert, suggestedCategory, ...}` |
| GET `/api/reflection/history` | own past sessions |

## Peer support
| GET `/api/peer/posts` | visible posts (alias only) with `replyCount`, `mine` |
|---|---|
| GET `/api/peer/posts/{id}` | post with replies |
| POST `/api/peer/posts` | `{title, content}` |
| POST `/api/peer/posts/{id}/replies` | `{content}` |
| POST `/api/peer/posts/{id}/report` | `{reason}` (5–500 chars; once per user per post) |

## Resources
| GET `/api/resources?category=SELF_CARE` | any logged-in user; category optional |
|---|---|
| GET `/api/resources/{id}` | |

Categories: STRESS_MANAGEMENT, ACADEMIC_PRESSURE, SLEEP_HABITS, EMOTIONAL_WELLBEING, TIME_MANAGEMENT, SELF_CARE,
PROFESSIONAL_SUPPORT.

## Admin (ROLE_ADMIN only; students get 403)
| GET `/api/admin/stats` | counts only |
|---|---|
| GET `/api/admin/users` · PUT `/api/admin/users/{id}/status` | `{status: ACTIVE|SUSPENDED}`; cannot change own account; suspension revokes sessions |
| POST `/api/admin/resources` · PUT/DELETE `/api/admin/resources/{id}` | `{title, category, description, content}` |
| GET `/api/admin/posts` · PUT `/api/admin/posts/{id}/status` | `{status: ACTIVE|HIDDEN}` |
| GET `/api/admin/reports?status=OPEN` · PUT `/api/admin/reports/{id}/resolve` | `{action: HIDE_POST|DISMISS}` |
