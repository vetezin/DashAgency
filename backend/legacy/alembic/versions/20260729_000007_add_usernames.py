"""add usernames

Revision ID: 20260729_000007
Revises: 20260728_000006
Create Date: 2026-07-29 00:00:07
"""

from typing import Sequence, Union

from alembic import op


revision: str = "20260729_000007"
down_revision: Union[str, None] = "20260728_000006"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.execute(
        """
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
        """
    )


def downgrade() -> None:
    op.execute(
        """
        DROP INDEX IF EXISTS uq_users_username_lower;

        ALTER TABLE users
            DROP CONSTRAINT IF EXISTS users_username_format_check,
            DROP COLUMN IF EXISTS username;
        """
    )
