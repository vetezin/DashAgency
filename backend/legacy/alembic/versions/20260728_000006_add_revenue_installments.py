"""add revenue installments

Revision ID: 20260728_000006
Revises: 20260728_000005
Create Date: 2026-07-28 00:00:06
"""

from typing import Sequence, Union

from alembic import op


revision: str = "20260728_000006"
down_revision: Union[str, None] = "20260728_000005"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.execute(
        """
        ALTER TABLE revenues
            ADD COLUMN installment_group_id UUID,
            ADD COLUMN installment_number INTEGER NOT NULL DEFAULT 1,
            ADD COLUMN installment_count INTEGER NOT NULL DEFAULT 1,
            ADD COLUMN total_amount NUMERIC(12,2);

        UPDATE revenues
        SET
            installment_group_id = md5(random()::text || clock_timestamp()::text)::uuid,
            total_amount = amount
        WHERE installment_group_id IS NULL OR total_amount IS NULL;

        ALTER TABLE revenues
            ALTER COLUMN project_id SET NOT NULL,
            ALTER COLUMN client_id SET NOT NULL,
            ALTER COLUMN installment_group_id SET NOT NULL,
            ALTER COLUMN total_amount SET NOT NULL,
            ADD CONSTRAINT revenues_installment_number_check CHECK (installment_number >= 1),
            ADD CONSTRAINT revenues_installment_count_check CHECK (installment_count BETWEEN 1 AND 60),
            ADD CONSTRAINT revenues_installment_sequence_check CHECK (installment_number <= installment_count),
            ADD CONSTRAINT revenues_total_amount_check CHECK (total_amount > 0);

        CREATE INDEX idx_revenues_project_id ON revenues(project_id);
        CREATE INDEX idx_revenues_installment_group_id ON revenues(installment_group_id);
        """
    )


def downgrade() -> None:
    op.execute(
        """
        DROP INDEX IF EXISTS idx_revenues_installment_group_id;
        DROP INDEX IF EXISTS idx_revenues_project_id;

        ALTER TABLE revenues
            DROP CONSTRAINT IF EXISTS revenues_total_amount_check,
            DROP CONSTRAINT IF EXISTS revenues_installment_sequence_check,
            DROP CONSTRAINT IF EXISTS revenues_installment_count_check,
            DROP CONSTRAINT IF EXISTS revenues_installment_number_check,
            ALTER COLUMN client_id DROP NOT NULL,
            ALTER COLUMN project_id DROP NOT NULL,
            DROP COLUMN IF EXISTS total_amount,
            DROP COLUMN IF EXISTS installment_count,
            DROP COLUMN IF EXISTS installment_number,
            DROP COLUMN IF EXISTS installment_group_id;
        """
    )
