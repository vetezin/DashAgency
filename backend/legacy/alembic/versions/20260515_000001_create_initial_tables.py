"""create initial tables

Revision ID: 20260515_000001
Revises:
Create Date: 2026-05-15 00:00:01
"""

from typing import Sequence, Union

from alembic import op


revision: str = "20260515_000001"
down_revision: Union[str, None] = None
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.execute(
        """
        CREATE TABLE companies (
            id BIGSERIAL PRIMARY KEY,
            name VARCHAR(120) NOT NULL,
            created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
            updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
        );

        CREATE TABLE users (
            id BIGSERIAL PRIMARY KEY,
            company_id BIGINT NOT NULL REFERENCES companies(id),
            name VARCHAR(120) NOT NULL,
            email VARCHAR(255) NOT NULL UNIQUE,
            password_hash VARCHAR(255) NOT NULL,
            is_active BOOLEAN NOT NULL DEFAULT TRUE,
            created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
            updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
        );

        CREATE TABLE clients (
            id BIGSERIAL PRIMARY KEY,
            company_id BIGINT NOT NULL REFERENCES companies(id),
            name VARCHAR(120) NOT NULL,
            email VARCHAR(255),
            is_active BOOLEAN NOT NULL DEFAULT TRUE,
            created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
            updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
        );

        CREATE TABLE projects (
            id BIGSERIAL PRIMARY KEY,
            company_id BIGINT NOT NULL REFERENCES companies(id),
            client_id BIGINT NOT NULL REFERENCES clients(id),
            name VARCHAR(120) NOT NULL,
            expected_revenue NUMERIC(12,2) NOT NULL DEFAULT 0,
            expected_cost NUMERIC(12,2) NOT NULL DEFAULT 0,
            status VARCHAR(30) NOT NULL,
            created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
            updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
        );

        CREATE TABLE categories (
            id BIGSERIAL PRIMARY KEY,
            company_id BIGINT NOT NULL REFERENCES companies(id),
            name VARCHAR(80) NOT NULL,
            type VARCHAR(20) NOT NULL,
            is_active BOOLEAN NOT NULL DEFAULT TRUE,
            created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
            updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
            CONSTRAINT categories_type_check CHECK (type IN ('revenue', 'expense'))
        );

        CREATE TABLE revenues (
            id BIGSERIAL PRIMARY KEY,
            company_id BIGINT NOT NULL REFERENCES companies(id),
            client_id BIGINT REFERENCES clients(id),
            project_id BIGINT REFERENCES projects(id),
            category_id BIGINT REFERENCES categories(id),
            amount NUMERIC(12,2) NOT NULL,
            due_date DATE NOT NULL,
            status VARCHAR(20) NOT NULL,
            description VARCHAR(255),
            created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
            updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
            CONSTRAINT revenues_amount_check CHECK (amount > 0),
            CONSTRAINT revenues_status_check CHECK (status IN ('received', 'pending', 'cancelled'))
        );

        CREATE TABLE expenses (
            id BIGSERIAL PRIMARY KEY,
            company_id BIGINT NOT NULL REFERENCES companies(id),
            project_id BIGINT REFERENCES projects(id),
            category_id BIGINT NOT NULL REFERENCES categories(id),
            amount NUMERIC(12,2) NOT NULL,
            due_date DATE NOT NULL,
            status VARCHAR(20) NOT NULL,
            description VARCHAR(255),
            created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
            updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
            CONSTRAINT expenses_amount_check CHECK (amount > 0),
            CONSTRAINT expenses_status_check CHECK (status IN ('paid', 'pending', 'cancelled'))
        );

        CREATE INDEX idx_clients_company_id ON clients(company_id);
        CREATE INDEX idx_projects_company_id ON projects(company_id);
        CREATE INDEX idx_projects_client_id ON projects(client_id);
        CREATE INDEX idx_categories_company_id ON categories(company_id);
        CREATE INDEX idx_revenues_company_id ON revenues(company_id);
        CREATE INDEX idx_revenues_due_date ON revenues(due_date);
        CREATE INDEX idx_expenses_company_id ON expenses(company_id);
        CREATE INDEX idx_expenses_due_date ON expenses(due_date);
        """
    )


def downgrade() -> None:
    op.execute(
        """
        DROP TABLE IF EXISTS expenses;
        DROP TABLE IF EXISTS revenues;
        DROP TABLE IF EXISTS categories;
        DROP TABLE IF EXISTS projects;
        DROP TABLE IF EXISTS clients;
        DROP TABLE IF EXISTS users;
        DROP TABLE IF EXISTS companies;
        """
    )

