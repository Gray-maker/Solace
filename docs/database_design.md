# Database design

## Relationships (ER overview)
```
users 1───* mood_entries
users 1───* journal_entries
users 1───* reflection_sessions
users 1───* auth_sessions
users 1───* peer_posts 1───* peer_replies *───1 users
users 1───* content_reports *───1 peer_posts        (reporter, reported post)
users 1───* wellness_resources (created_by, optional)
```
* `ON DELETE CASCADE` on user-owned tables: deleting a user removes their private data and posts.
* `wellness_resources.created_by` is `ON DELETE SET NULL`: resources survive if an admin account is removed.
* `content_reports` has a unique key `(reporter_user_id, reported_post_id)`: a user can report a post once.

## Constraints and indexes
* `users.email` and `users.anonymous_alias` are unique; email is stored lower-case.
* `CHECK` constraints restrict role, status, mood and category values to the allowed sets.
* Composite indexes support the main queries: `(user_id, recorded_at)`, `(user_id, created_at)`,
  `(status, created_at)` for the community list, `(post_id, created_at)` for replies.
* All columns are `NOT NULL` except optional notes (`mood_entries.description`) and `wellness_resources.created_by`.

## Normalisation
Each table describes one thing. Posts/replies store an **alias snapshot** (a deliberate small denormalisation) so
old posts keep the alias used when written even if the user later changes it.

## Tables added beyond the brief
`auth_sessions` (server-side login sessions) and the `users.anonymous_alias` column.

See `database/data_dictionary.md` for every column, `database/schema.sql` for the DDL and `database/seed.sql` for
**synthetic** sample data.
