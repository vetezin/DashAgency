"""add project profile fields

Revision ID: 20260728_000005
Revises: 20260728_000004
Create Date: 2026-07-28 00:00:05
"""

from typing import Sequence, Union

from alembic import op


revision: str = "20260728_000005"
down_revision: Union[str, None] = "20260728_000004"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.execute(
        """
        ALTER TABLE projects
            ADD COLUMN description TEXT;

        ALTER TABLE projects
            ADD CONSTRAINT projects_expected_revenue_check CHECK (expected_revenue >= 0),
            ADD CONSTRAINT projects_expected_cost_check CHECK (expected_cost >= 0),
            ADD CONSTRAINT projects_status_check
                CHECK (status IN ('planned', 'active', 'paused', 'completed', 'cancelled'));

        CREATE UNIQUE INDEX uq_projects_company_name
            ON projects(company_id, LOWER(name));
        """
    )


def downgrade() -> None:
    op.execute(
        """
        DROP INDEX IF EXISTS uq_projects_company_name;

        ALTER TABLE projects
            DROP CONSTRAINT IF EXISTS projects_status_check,
            DROP CONSTRAINT IF EXISTS projects_expected_cost_check,
            DROP CONSTRAINT IF EXISTS projects_expected_revenue_check,
            DROP COLUMN IF EXISTS description;
        """
    )
