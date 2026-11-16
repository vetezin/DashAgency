"""add expense installments

Revision ID: 20260729_000008
Revises: 20260729_000007
Create Date: 2026-07-29 00:00:08
"""

from typing import Sequence, Union

from alembic import op


revision: str = "20260729_000008"
down_revision: Union[str, None] = "20260729_000007"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.execute(
        """
        ALTER TABLE expenses
            ADD COLUMN installment_group_id UUID,
            ADD COLUMN installment_number INTEGER NOT NULL DEFAULT 1,
            ADD COLUMN installment_count INTEGER NOT NULL DEFAULT 1,
            ADD COLUMN total_amount NUMERIC(12,2);

        UPDATE expenses
        SET
            installment_group_id = md5(random()::text || clock_timestamp()::text)::uuid,
            total_amount = amount
        WHERE installment_group_id IS NULL OR total_amount IS NULL;

        ALTER TABLE expenses
            ALTER COLUMN project_id SET NOT NULL,
            ALTER COLUMN category_id DROP NOT NULL,
            ALTER COLUMN installment_group_id SET NOT NULL,
            ALTER COLUMN total_amount SET NOT NULL,
            ADD CONSTRAINT expenses_installment_number_check CHECK (installment_number >= 1),
            ADD CONSTRAINT expenses_installment_count_check CHECK (installment_count BETWEEN 1 AND 60),
            ADD CONSTRAINT expenses_installment_sequence_check CHECK (installment_number <= installment_count),
            ADD CONSTRAINT expenses_total_amount_check CHECK (total_amount > 0);

        CREATE INDEX idx_expenses_project_id ON expenses(project_id);
        CREATE INDEX idx_expenses_installment_group_id ON expenses(installment_group_id);
        """
    )


def downgrade() -> None:
    op.execute(
        """
        DROP INDEX IF EXISTS idx_expenses_installment_group_id;
        DROP INDEX IF EXISTS idx_expenses_project_id;

        ALTER TABLE expenses
            DROP CONSTRAINT IF EXISTS expenses_total_amount_check,
            DROP CONSTRAINT IF EXISTS expenses_installment_sequence_check,
            DROP CONSTRAINT IF EXISTS expenses_installment_count_check,
            DROP CONSTRAINT IF EXISTS expenses_installment_number_check,
            ALTER COLUMN category_id SET NOT NULL,
            ALTER COLUMN project_id DROP NOT NULL,
            DROP COLUMN IF EXISTS total_amount,
            DROP COLUMN IF EXISTS installment_count,
            DROP COLUMN IF EXISTS installment_number,
            DROP COLUMN IF EXISTS installment_group_id;
        """
    )
