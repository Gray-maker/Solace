# MWUS Data Dictionary

Database: `mwus_db` (MySQL 8, `utf8mb4`). Types shown are MySQL types. "FK" = foreign key.
Dates use `DATETIME(6)` and are filled by the application (Java `LocalDateTime`) or by MySQL defaults.

## users
Accounts for students and administrators.

| Column | Type | Null | Notes |
|---|---|---|---|
| id | BIGINT AI | no | Primary key |
| full_name | VARCHAR(100) | no | Private. Never shown to other students |
| email | VARCHAR(255) | no | **Unique**. Stored lower-case. Private |
| password_hash | VARCHAR(100) | no | BCrypt hash (about 60 chars). Never returned by the API |
| role | VARCHAR(20) | no | `STUDENT` or `ADMIN` (CHECK) |
| account_status | VARCHAR(20) | no | `ACTIVE` or `SUSPENDED` (CHECK) |
| anonymous_alias | VARCHAR(50) | no | **Unique** public pseudonym used in peer support |
| created_at / updated_at | DATETIME(6) | no | Row timestamps |

## mood_entries
| Column | Type | Null | Notes |
|---|---|---|---|
| id | BIGINT AI | no | PK |
| user_id | BIGINT | no | FK -> users.id (CASCADE). Owner of the entry |
| mood | VARCHAR(20) | no | One of VERY_HAPPY, HAPPY, NEUTRAL, SAD, ANXIOUS, STRESSED, ANGRY, TIRED |
| description | VARCHAR(1000) | yes | Optional note |
| recorded_at | DATETIME(6) | no | When the mood was felt (cannot be in the future) |
| created_at | DATETIME(6) | no | When the row was created |

Index: `(user_id, recorded_at)`.

## journal_entries
| Column | Type | Null | Notes |
|---|---|---|---|
| id | BIGINT AI | no | PK |
| user_id | BIGINT | no | FK -> users.id (CASCADE). Private to this user |
| title | VARCHAR(150) | no | |
| content | TEXT | no | App limit: 10,000 characters |
| created_at / updated_at | DATETIME(6) | no | |

## peer_posts
| Column | Type | Null | Notes |
|---|---|---|---|
| id | BIGINT AI | no | PK |
| user_id | BIGINT | no | FK -> users.id. Kept for moderation/security. **Never returned to students** |
| anonymous_alias | VARCHAR(50) | no | Alias at posting time (a snapshot) |
| title | VARCHAR(150) | no | |
| content | VARCHAR(5000) | no | |
| status | VARCHAR(20) | no | `ACTIVE` (visible) or `HIDDEN` (removed by a moderator) |
| created_at / updated_at | DATETIME(6) | no | |

## peer_replies
| Column | Type | Null | Notes |
|---|---|---|---|
| id | BIGINT AI | no | PK |
| post_id | BIGINT | no | FK -> peer_posts.id (CASCADE) |
| user_id | BIGINT | no | FK -> users.id (CASCADE). Not shown publicly |
| anonymous_alias | VARCHAR(50) | no | Alias snapshot |
| content | VARCHAR(2000) | no | |
| created_at | DATETIME(6) | no | |

## wellness_resources
| Column | Type | Null | Notes |
|---|---|---|---|
| id | BIGINT AI | no | PK |
| title | VARCHAR(150) | no | |
| category | VARCHAR(30) | no | STRESS_MANAGEMENT, ACADEMIC_PRESSURE, SLEEP_HABITS, EMOTIONAL_WELLBEING, TIME_MANAGEMENT, SELF_CARE, PROFESSIONAL_SUPPORT |
| description | VARCHAR(500) | no | Short summary |
| content | TEXT | no | Full article (App limit: 10,000 characters) |
| created_by | BIGINT | yes | FK -> users.id (SET NULL). Admin who created it |
| created_at / updated_at | DATETIME(6) | no | |

## content_reports
| Column | Type | Null | Notes |
|---|---|---|---|
| id | BIGINT AI | no | PK |
| reporter_user_id | BIGINT | no | FK -> users.id (CASCADE) |
| reported_post_id | BIGINT | no | FK -> peer_posts.id (CASCADE) |
| reason | VARCHAR(500) | no | |
| status | VARCHAR(20) | no | `OPEN`, `DISMISSED`, `ACTION_TAKEN` |
| created_at | DATETIME(6) | no | |

Unique `(reporter_user_id, reported_post_id)`: one report per user per post.

## reflection_sessions
| Column | Type | Null | Notes |
|---|---|---|---|
| id | BIGINT AI | no | PK |
| user_id | BIGINT | no | FK -> users.id (CASCADE). Private |
| prompt | VARCHAR(500) | no | The reflective prompt shown |
| user_response | VARCHAR(5000) | no | What the user typed |
| assistant_response | VARCHAR(5000) | no | The assistant's reply |
| created_at | DATETIME(6) | no | |

## auth_sessions  *(added table, not in the original brief)*
| Column | Type | Null | Notes |
|---|---|---|---|
| id | BIGINT AI | no | PK |
| token_hash | CHAR(64) | no | **Unique**. SHA-256 (hex) of the login token. The raw token is never stored |
| user_id | BIGINT | no | FK -> users.id (CASCADE) |
| created_at / expires_at | DATETIME(6) | no | Expired rows are ignored |
