"""add company profile fields

Revision ID: 20260727_000003
Revises: 20260515_000002
Create Date: 2026-07-27 00:00:03
"""

from typing import Sequence, Union

from alembic import op


revision: str = "20260727_000003"
down_revision: Union[str, None] = "20260515_000002"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.execute(
        """
        ALTER TABLE companies
            ADD COLUMN cnpj VARCHAR(14),
            ADD COLUMN email VARCHAR(255),
            ADD COLUMN phone VARCHAR(11),
            ADD COLUMN address VARCHAR(255),
            ADD COLUMN website VARCHAR(255),
            ADD COLUMN timezone VARCHAR(50) NOT NULL DEFAULT 'America/Sao_Paulo';

        CREATE UNIQUE INDEX uq_companies_cnpj
            ON companies(cnpj)
            WHERE cnpj IS NOT NULL;
        """
    )


def downgrade() -> None:
    op.execute(
        """
        DROP INDEX IF EXISTS uq_companies_cnpj;

        ALTER TABLE companies
            DROP COLUMN IF EXISTS timezone,
            DROP COLUMN IF EXISTS website,
            DROP COLUMN IF EXISTS address,
            DROP COLUMN IF EXISTS phone,
            DROP COLUMN IF EXISTS email,
            DROP COLUMN IF EXISTS cnpj;
        """
    )
