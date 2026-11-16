from typing import Any

from psycopg import Connection

from app.modules.auth.schemas import RegisterCompanyRequest, UserAuthContextRecord


class AuthRepository:
    def __init__(self, db: Connection[Any]) -> None:
        self.db = db

    def find_user_by_identifier(self, identifier: str) -> UserAuthContextRecord | None:
        query = """
            SELECT
                u.id,
                u.company_id,
                c.name AS company_name,
                c.status AS company_status,
                u.name,
                u.username,
                u.email,
                u.password_hash,
                u.is_active,
                u.role,
                s.id AS subscription_id,
                s.status AS subscription_status,
                s.expires_at AS subscription_expires_at,
                p.id AS plan_id,
                p.code AS plan_code,
                p.name AS plan_name
            FROM users u
            JOIN companies c ON c.id = u.company_id
            LEFT JOIN subscriptions s ON s.company_id = c.id
            LEFT JOIN plans p ON p.id = s.plan_id
            WHERE LOWER(u.email) = %(identifier)s
               OR LOWER(u.username) = %(identifier)s
            LIMIT 1
        """
        with self.db.cursor() as cursor:
            cursor.execute(query, {"identifier": identifier.strip().lower()})
            row = cursor.fetchone()

        return UserAuthContextRecord.model_validate(row) if row else None

    def find_active_user_by_id(self, user_id: int) -> UserAuthContextRecord | None:
        query = """
            SELECT
                u.id,
                u.company_id,
                c.name AS company_name,
                c.status AS company_status,
                u.name,
                u.username,
                u.email,
                u.password_hash,
                u.is_active,
                u.role,
                s.id AS subscription_id,
                s.status AS subscription_status,
                s.expires_at AS subscription_expires_at,
                p.id AS plan_id,
                p.code AS plan_code,
                p.name AS plan_name
            FROM users u
            JOIN companies c ON c.id = u.company_id
            LEFT JOIN subscriptions s ON s.company_id = c.id
            LEFT JOIN plans p ON p.id = s.plan_id
            WHERE u.id = %(user_id)s
              AND u.is_active = TRUE
            LIMIT 1
        """
        with self.db.cursor() as cursor:
            cursor.execute(query, {"user_id": user_id})
            row = cursor.fetchone()

        return UserAuthContextRecord.model_validate(row) if row else None

    def get_default_plan(self) -> dict[str, Any]:
        query = """
            SELECT id, code, name
            FROM plans
            WHERE active = TRUE
            ORDER BY id ASC
            LIMIT 1
        """
        with self.db.cursor() as cursor:
            cursor.execute(query)
            row = cursor.fetchone()

        if row is None:
            raise ValueError("Nenhum plano ativo disponivel para cadastro inicial.")

        return row

    def create_company_owner_with_pending_subscription(
        self,
        payload: RegisterCompanyRequest,
        password_hash: str,
    ) -> tuple[int, int, int]:
        plan = self.get_default_plan()

        try:
            with self.db.cursor() as cursor:
                cursor.execute(
                    """
                    INSERT INTO companies (name, status)
                    VALUES (%(name)s, 'active')
                    RETURNING id
                    """,
                    {"name": payload.company_name.strip()},
                )
                company_id = cursor.fetchone()["id"]

                cursor.execute(
                    """
                    INSERT INTO users (company_id, name, username, email, password_hash, is_active, role)
                    VALUES (
                        %(company_id)s, %(name)s, %(username)s, %(email)s,
                        %(password_hash)s, TRUE, 'owner'
                    )
                    RETURNING id
                    """,
                    {
                        "company_id": company_id,
                        "name": payload.user_name.strip(),
                        "username": payload.username,
                        "email": payload.email.strip().lower(),
                        "password_hash": password_hash,
                    },
                )
                user_id = cursor.fetchone()["id"]

                cursor.execute(
                    """
                    INSERT INTO subscriptions (company_id, plan_id, status, starts_at, expires_at)
                    VALUES (%(company_id)s, %(plan_id)s, 'pending', NULL, NULL)
                    RETURNING id
                    """,
                    {"company_id": company_id, "plan_id": plan["id"]},
                )
                subscription_id = cursor.fetchone()["id"]

            self.db.commit()
        except Exception:
            self.db.rollback()
            raise

        return company_id, user_id, subscription_id
