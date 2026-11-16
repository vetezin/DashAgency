"""require financial categories

Revision ID: 20260729_000009
Revises: 20260729_000008
Create Date: 2026-07-29 00:00:09
"""

from typing import Sequence, Union

from alembic import op


revision: str = "20260729_000009"
down_revision: Union[str, None] = "20260729_000008"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.execute(
        """
        INSERT INTO categories (company_id, name, type, is_active)
        SELECT DISTINCT r.company_id, 'Servicos', 'revenue', TRUE
        FROM revenues r
        WHERE r.category_id IS NULL
          AND NOT EXISTS (
              SELECT 1 FROM categories c
              WHERE c.company_id = r.company_id
                AND c.type = 'revenue'
                AND LOWER(c.name) = LOWER('Servicos')
          );

        INSERT INTO categories (company_id, name, type, is_active)
        SELECT DISTINCT e.company_id, 'Software e ferramentas', 'expense', TRUE
        FROM expenses e
        WHERE e.category_id IS NULL
          AND NOT EXISTS (
              SELECT 1 FROM categories c
              WHERE c.company_id = e.company_id
                AND c.type = 'expense'
                AND LOWER(c.name) = LOWER('Software e ferramentas')
          );

        UPDATE revenues r
        SET category_id = c.id
        FROM categories c
        WHERE r.category_id IS NULL
          AND c.company_id = r.company_id
          AND c.type = 'revenue'
          AND LOWER(c.name) = LOWER('Servicos');

        UPDATE expenses e
        SET category_id = c.id
        FROM categories c
        WHERE e.category_id IS NULL
          AND c.company_id = e.company_id
          AND c.type = 'expense'
          AND LOWER(c.name) = LOWER('Software e ferramentas');

        ALTER TABLE revenues ALTER COLUMN category_id SET NOT NULL;
        ALTER TABLE expenses ALTER COLUMN category_id SET NOT NULL;

        CREATE UNIQUE INDEX uq_categories_company_type_name
            ON categories(company_id, type, LOWER(name));
        CREATE INDEX idx_revenues_category_id ON revenues(category_id);
        CREATE INDEX idx_expenses_category_id ON expenses(category_id);
        """
    )


def downgrade() -> None:
    op.execute(
        """
        DROP INDEX IF EXISTS idx_expenses_category_id;
        DROP INDEX IF EXISTS idx_revenues_category_id;
        DROP INDEX IF EXISTS uq_categories_company_type_name;
        ALTER TABLE expenses ALTER COLUMN category_id DROP NOT NULL;
        ALTER TABLE revenues ALTER COLUMN category_id DROP NOT NULL;
        """
    )
