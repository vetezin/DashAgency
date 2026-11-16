from __future__ import annotations

from typing import Any
from uuid import UUID, uuid4

from psycopg import Connection

from app.modules.revenues.schemas import RevenueCreate, RevenueResponse, RevenueUpdate
from app.modules.shared.installments import add_months, split_amount


class RevenueProjectNotFoundError(Exception):
    pass


class RevenueCategoryNotFoundError(Exception):
    pass


REVENUE_FIELDS = """
    r.id,
    r.company_id,
    r.client_id,
    c.name AS client_name,
    r.project_id,
    p.name AS project_name,
    r.category_id,
    cat.name AS category_name,
    r.amount,
    r.total_amount,
    r.due_date,
    r.status,
    r.description,
    r.installment_group_id,
    r.installment_number,
    r.installment_count,
    r.created_at,
    r.updated_at
"""


class RevenueRepository:
    def __init__(self, db: Connection[Any]) -> None:
        self.db = db

    def list(
        self,
        company_id: int,
        search: str | None = None,
        status_filter: str = "all",
        project_id: int | None = None,
        category_id: int | None = None,
    ) -> list[RevenueResponse]:
        conditions = ["r.company_id = %(company_id)s"]
        values: dict[str, object] = {"company_id": company_id}

        if search:
            conditions.append(
                "(r.description ILIKE %(search)s OR p.name ILIKE %(search)s OR cat.name ILIKE %(search)s)"
            )
            values["search"] = f"%{search.strip()}%"
        if status_filter != "all":
            conditions.append("r.status = %(status)s")
            values["status"] = status_filter
        if project_id is not None:
            conditions.append("r.project_id = %(project_id)s")
            values["project_id"] = project_id
        if category_id is not None:
            conditions.append("r.category_id = %(category_id)s")
            values["category_id"] = category_id

        query = f"""
            SELECT {REVENUE_FIELDS}
            FROM revenues r
            JOIN projects p ON p.id = r.project_id AND p.company_id = r.company_id
            JOIN clients c ON c.id = r.client_id AND c.company_id = r.company_id
            JOIN categories cat ON cat.id = r.category_id AND cat.company_id = r.company_id
            WHERE {" AND ".join(conditions)}
            ORDER BY r.due_date, r.installment_group_id, r.installment_number
        """
        with self.db.cursor() as cursor:
            cursor.execute(query, values)
            rows = cursor.fetchall()
        return [RevenueResponse.model_validate(row) for row in rows]

    def find_by_id(self, company_id: int, revenue_id: int) -> RevenueResponse | None:
        query = f"""
            SELECT {REVENUE_FIELDS}
            FROM revenues r
            JOIN projects p ON p.id = r.project_id AND p.company_id = r.company_id
            JOIN clients c ON c.id = r.client_id AND c.company_id = r.company_id
            JOIN categories cat ON cat.id = r.category_id AND cat.company_id = r.company_id
            WHERE r.id = %(revenue_id)s AND r.company_id = %(company_id)s
            LIMIT 1
        """
        with self.db.cursor() as cursor:
            cursor.execute(query, {"revenue_id": revenue_id, "company_id": company_id})
            row = cursor.fetchone()
        return RevenueResponse.model_validate(row) if row else None

    def create_installments(self, company_id: int, payload: RevenueCreate) -> list[RevenueResponse]:
        client_id = self._find_project_client(company_id, payload.project_id)
        self._ensure_category(company_id, payload.category_id)
        group_id = uuid4()
        amounts = split_amount(payload.total_amount, payload.installment_count)
        created_ids: list[int] = []

        query = """
            INSERT INTO revenues (
                company_id, client_id, project_id, category_id, amount,
                total_amount, due_date, status, description,
                installment_group_id, installment_number, installment_count
            )
            VALUES (
                %(company_id)s, %(client_id)s, %(project_id)s, %(category_id)s, %(amount)s,
                %(total_amount)s, %(due_date)s, %(status)s, %(description)s,
                %(installment_group_id)s, %(installment_number)s, %(installment_count)s
            )
            RETURNING id
        """

        try:
            with self.db.cursor() as cursor:
                for index, amount in enumerate(amounts):
                    cursor.execute(
                        query,
                        {
                            "company_id": company_id,
                            "client_id": client_id,
                            "project_id": payload.project_id,
                            "category_id": payload.category_id,
                            "amount": amount,
                            "total_amount": payload.total_amount,
                            "due_date": add_months(payload.due_date, index),
                            "status": payload.status,
                            "description": payload.description,
                            "installment_group_id": group_id,
                            "installment_number": index + 1,
                            "installment_count": payload.installment_count,
                        },
                    )
                    created_ids.append(int(cursor.fetchone()["id"]))
            self.db.commit()
        except Exception:
            self.db.rollback()
            raise

        created_revenues: list[RevenueResponse] = []
        for revenue_id in created_ids:
            revenue = self.find_by_id(company_id, revenue_id)
            if revenue is None:
                raise RuntimeError("Receita criada nao foi encontrada.")
            created_revenues.append(revenue)
        return created_revenues

    def update(self, company_id: int, revenue_id: int, payload: RevenueUpdate) -> RevenueResponse | None:
        client_id = self._find_project_client(company_id, payload.project_id)
        self._ensure_category(company_id, payload.category_id)
        query = """
            UPDATE revenues
            SET
                client_id = %(client_id)s,
                project_id = %(project_id)s,
                category_id = %(category_id)s,
                amount = %(amount)s,
                due_date = %(due_date)s,
                status = %(status)s,
                description = %(description)s,
                updated_at = NOW()
            WHERE id = %(revenue_id)s AND company_id = %(company_id)s
            RETURNING id
        """
        values = payload.model_dump(mode="python")
        values.update({"company_id": company_id, "revenue_id": revenue_id, "client_id": client_id})
        updated_id = self._write_id(query, values)
        return self.find_by_id(company_id, updated_id) if updated_id is not None else None

    def update_status(self, company_id: int, revenue_id: int, revenue_status: str) -> RevenueResponse | None:
        updated_id = self._write_id(
            """
            UPDATE revenues
            SET status = %(status)s, updated_at = NOW()
            WHERE id = %(revenue_id)s AND company_id = %(company_id)s
            RETURNING id
            """,
            {"company_id": company_id, "revenue_id": revenue_id, "status": revenue_status},
        )
        return self.find_by_id(company_id, updated_id) if updated_id is not None else None

    def delete_group(self, company_id: int, group_id: UUID) -> bool:
        try:
            with self.db.cursor() as cursor:
                cursor.execute(
                    """
                    DELETE FROM revenues
                    WHERE installment_group_id = %(group_id)s AND company_id = %(company_id)s
                    RETURNING id
                    """,
                    {"group_id": group_id, "company_id": company_id},
                )
                rows = cursor.fetchall()
            self.db.commit()
            return len(rows) > 0
        except Exception:
            self.db.rollback()
            raise

    def _find_project_client(self, company_id: int, project_id: int) -> int:
        with self.db.cursor() as cursor:
            cursor.execute(
                """
                SELECT client_id
                FROM projects
                WHERE id = %(project_id)s AND company_id = %(company_id)s
                LIMIT 1
                """,
                {"project_id": project_id, "company_id": company_id},
            )
            row = cursor.fetchone()
        if row is None:
            raise RevenueProjectNotFoundError
        return int(row["client_id"])

    def _ensure_category(self, company_id: int, category_id: int) -> None:
        with self.db.cursor() as cursor:
            cursor.execute(
                """
                SELECT id
                FROM categories
                WHERE id = %(category_id)s
                  AND company_id = %(company_id)s
                  AND type = 'revenue'
                  AND is_active = TRUE
                LIMIT 1
                """,
                {"category_id": category_id, "company_id": company_id},
            )
            if cursor.fetchone() is None:
                raise RevenueCategoryNotFoundError

    def _write_id(self, query: str, values: dict[str, object]) -> int | None:
        try:
            with self.db.cursor() as cursor:
                cursor.execute(query, values)
                row = cursor.fetchone()
            if row is None:
                self.db.rollback()
                return None
            self.db.commit()
            return int(row["id"])
        except Exception:
            self.db.rollback()
            raise
