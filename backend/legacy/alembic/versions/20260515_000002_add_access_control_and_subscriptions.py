"""add access control and subscriptions

Revision ID: 20260515_000002
Revises: 20260515_000001
Create Date: 2026-05-15 00:00:02
"""

from typing import Sequence, Union

from alembic import op


revision: str = "20260515_000002"
down_revision: Union[str, None] = "20260515_000001"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.execute(
        """
        ALTER TABLE companies
            ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'active',
            ADD CONSTRAINT companies_status_check CHECK (status IN ('active', 'inactive', 'blocked'));

        ALTER TABLE users
            ADD COLUMN role VARCHAR(20) NOT NULL DEFAULT 'owner',
            ADD CONSTRAINT users_role_check CHECK (role IN ('owner', 'admin', 'member'));

        CREATE TABLE plans (
            id BIGSERIAL PRIMARY KEY,
            code VARCHAR(50) NOT NULL UNIQUE,
            name VARCHAR(120) NOT NULL,
            price_cents INTEGER NOT NULL DEFAULT 0,
            max_users INTEGER NOT NULL DEFAULT 1,
            max_clients INTEGER NOT NULL DEFAULT 10,
            active BOOLEAN NOT NULL DEFAULT TRUE,
            created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
            updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
        );

        CREATE TABLE subscriptions (
            id BIGSERIAL PRIMARY KEY,
            company_id BIGINT NOT NULL REFERENCES companies(id) ON DELETE CASCADE,
            plan_id BIGINT NOT NULL REFERENCES plans(id),
            status VARCHAR(20) NOT NULL,
            starts_at TIMESTAMPTZ,
            expires_at TIMESTAMPTZ,
            created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
            updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
            CONSTRAINT subscriptions_status_check CHECK (status IN ('pending', 'active', 'expired', 'canceled', 'trial'))
        );

        CREATE UNIQUE INDEX uq_subscriptions_company_id ON subscriptions(company_id);
        CREATE INDEX idx_subscriptions_status ON subscriptions(status);

        INSERT INTO plans (code, name, price_cents, max_users, max_clients, active)
        VALUES ('starter', 'Starter', 0, 3, 20, TRUE);
        """
    )


def downgrade() -> None:
    op.execute(
        """
        DROP INDEX IF EXISTS idx_subscriptions_status;
        DROP INDEX IF EXISTS uq_subscriptions_company_id;
        DROP TABLE IF EXISTS subscriptions;
        DROP TABLE IF EXISTS plans;

        ALTER TABLE users
            DROP CONSTRAINT IF EXISTS users_role_check,
            DROP COLUMN IF EXISTS role;

        ALTER TABLE companies
            DROP CONSTRAINT IF EXISTS companies_status_check,
            DROP COLUMN IF EXISTS status;
        """
    )

