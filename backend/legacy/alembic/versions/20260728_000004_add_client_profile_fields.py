"""add client profile fields

Revision ID: 20260728_000004
Revises: 20260727_000003
Create Date: 2026-07-28 00:00:04
"""

from typing import Sequence, Union

from alembic import op


revision: str = "20260728_000004"
down_revision: Union[str, None] = "20260727_000003"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.execute(
        """
        ALTER TABLE clients
            ADD COLUMN company_name VARCHAR(120) NOT NULL DEFAULT '',
            ADD COLUMN document VARCHAR(14) NOT NULL DEFAULT '',
            ADD COLUMN phone VARCHAR(11) NOT NULL DEFAULT '',
            ADD COLUMN address VARCHAR(255),
            ADD COLUMN notes TEXT;

        CREATE UNIQUE INDEX uq_clients_company_email
            ON clients(company_id, LOWER(email))
            WHERE email IS NOT NULL;

        CREATE UNIQUE INDEX uq_clients_company_document
            ON clients(company_id, document)
            WHERE document <> '';
        """
    )


def downgrade() -> None:
    op.execute(
        """
        DROP INDEX IF EXISTS uq_clients_company_document;
        DROP INDEX IF EXISTS uq_clients_company_email;

        ALTER TABLE clients
            DROP COLUMN IF EXISTS notes,
            DROP COLUMN IF EXISTS address,
            DROP COLUMN IF EXISTS phone,
            DROP COLUMN IF EXISTS document,
            DROP COLUMN IF EXISTS company_name;
        """
    )
