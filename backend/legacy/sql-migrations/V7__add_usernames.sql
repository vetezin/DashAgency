ALTER TABLE users
    ADD COLUMN username VARCHAR(30);

UPDATE users
SET username = LEFT(
    LOWER(REGEXP_REPLACE(SPLIT_PART(email, '@', 1), '[^a-z0-9._-]', '', 'g')),
    30
);

UPDATE users
SET username = 'user-' || id
WHERE username IS NULL OR LENGTH(username) < 3;

WITH duplicate_usernames AS (
    SELECT id, ROW_NUMBER() OVER (PARTITION BY username ORDER BY id) AS position
    FROM users
)
UPDATE users AS target
SET username = LEFT(target.username, 20) || '-' || target.id
FROM duplicate_usernames
WHERE target.id = duplicate_usernames.id
  AND duplicate_usernames.position > 1;

ALTER TABLE users
    ALTER COLUMN username SET NOT NULL,
    ADD CONSTRAINT users_username_format_check
        CHECK (username ~ '^[a-z0-9._-]{3,30}$');

CREATE UNIQUE INDEX uq_users_username_lower ON users(LOWER(username));
