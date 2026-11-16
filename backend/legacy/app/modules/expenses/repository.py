from __future__ import annotations

from typing import Any
from uuid import UUID, uuid4

from psycopg import Connection

from app.modules.expenses.schemas import ExpenseCreate, ExpenseResponse, ExpenseUpdate
from app.modules.shared.installments import add_months, split_amount


class ExpenseProjectNotFoundError(Exception):
    pass


class ExpenseCategoryNotFoundError(Exception):
    pass


EXPENSE_FIELDS = """
    e.id,
    e.company_id,
    e.project_id,
    p.name AS project_name,
    e.category_id,
    cat.name AS category_name,
    e.amount,
    e.total_amount,
    e.due_date,
    e.status,
    e.description,
    e.installment_group_id,
    e.installment_number,
    e.installment_count,
    e.created_at,
    e.updated_at
"""


class ExpenseRepository:
    def __init__(self, db: Connection[Any]) -> None:
        self.db = db

    def list(
        self,
        company_id: int,
        search: str | None = None,
        status_filter: str = "all",
        project_id: int | None = None,
        category_id: int | None = None,
    ) -> list[ExpenseResponse]:
        conditions = ["e.company_id = %(company_id)s"]
        values: dict[str, object] = {"company_id": company_id}

        if search:
            conditions.append(
                "(e.description ILIKE %(search)s OR p.name ILIKE %(search)s OR cat.name ILIKE %(search)s)"
            )
            values["search"] = f"%{search.strip()}%"
        if status_filter != "all":
            conditions.append("e.status = %(status)s")
            values["status"] = status_filter
        if project_id is not None:
            conditions.append("e.project_id = %(project_id)s")
            values["project_id"] = project_id
        if category_id is not None:
            conditions.append("e.category_id = %(category_id)s")
            values["category_id"] = category_id

        query = f"""
            SELECT {EXPENSE_FIELDS}
            FROM expenses e
            JOIN projects p ON p.id = e.project_id AND p.company_id = e.company_id
            JOIN categories cat ON cat.id = e.category_id AND cat.company_id = e.company_id
            WHERE {" AND ".join(conditions)}
            ORDER BY e.due_date, e.installment_group_id, e.installment_number
        """
        with self.db.cursor() as cursor:
            cursor.execute(query, values)
            rows = cursor.fetchall()
        return [ExpenseResponse.model_validate(row) for row in rows]

    def find_by_id(self, company_id: int, expense_id: int) -> ExpenseResponse | None:
        query = f"""
            SELECT {EXPENSE_FIELDS}
            FROM expenses e
            JOIN projects p ON p.id = e.project_id AND p.company_id = e.company_id
            JOIN categories cat ON cat.id = e.category_id AND cat.company_id = e.company_id
            WHERE e.id = %(expense_id)s AND e.company_id = %(company_id)s
            LIMIT 1
        """
        with self.db.cursor() as cursor:
            cursor.execute(query, {"expense_id": expense_id, "company_id": company_id})
            row = cursor.fetchone()
        return ExpenseResponse.model_validate(row) if row else None

    def create_installments(self, company_id: int, payload: ExpenseCreate) -> list[ExpenseResponse]:
        self._ensure_project(company_id, payload.project_id)
        self._ensure_category(company_id, payload.category_id)
        group_id = uuid4()
        amounts = split_amount(payload.total_amount, payload.installment_count)
        created_ids: list[int] = []

        query = """
            INSERT INTO expenses (
                company_id, project_id, category_id, amount, total_amount,
                due_date, status, description, installment_group_id,
                installment_number, installment_count
            )
            VALUES (
                %(company_id)s, %(project_id)s, %(category_id)s, %(amount)s, %(total_amount)s,
                %(due_date)s, %(status)s, %(description)s, %(installment_group_id)s,
                %(installment_number)s, %(installment_count)s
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

        created_expenses: list[ExpenseResponse] = []
        for expense_id in created_ids:
            expense = self.find_by_id(company_id, expense_id)
            if expense is None:
                raise RuntimeError("Despesa criada nao foi encontrada.")
            created_expenses.append(expense)
        return created_expenses

    def update(self, company_id: int, expense_id: int, payload: ExpenseUpdate) -> ExpenseResponse | None:
        self._ensure_project(company_id, payload.project_id)
        self._ensure_category(company_id, payload.category_id)
        query = """
            UPDATE expenses
            SET
                project_id = %(project_id)s,
                category_id = %(category_id)s,
                amount = %(amount)s,
                due_date = %(due_date)s,
                status = %(status)s,
                description = %(description)s,
                updated_at = NOW()
            WHERE id = %(expense_id)s AND company_id = %(company_id)s
            RETURNING id
        """
        values = payload.model_dump(mode="python")
        values.update({"company_id": company_id, "expense_id": expense_id})
        updated_id = self._write_id(query, values)
        return self.find_by_id(company_id, updated_id) if updated_id is not None else None

    def update_status(self, company_id: int, expense_id: int, expense_status: str) -> ExpenseResponse | None:
        updated_id = self._write_id(
            """
            UPDATE expenses
            SET status = %(status)s, updated_at = NOW()
            WHERE id = %(expense_id)s AND company_id = %(company_id)s
            RETURNING id
            """,
            {"company_id": company_id, "expense_id": expense_id, "status": expense_status},
        )
        return self.find_by_id(company_id, updated_id) if updated_id is not None else None

    def delete_group(self, company_id: int, group_id: UUID) -> bool:
        try:
            with self.db.cursor() as cursor:
                cursor.execute(
                    """
                    DELETE FROM expenses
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

    def _ensure_project(self, company_id: int, project_id: int) -> None:
        with self.db.cursor() as cursor:
            cursor.execute(
                """
                SELECT id
                FROM projects
                WHERE id = %(project_id)s AND company_id = %(company_id)s
                LIMIT 1
                """,
                {"project_id": project_id, "company_id": company_id},
            )
            if cursor.fetchone() is None:
                raise ExpenseProjectNotFoundError

    def _ensure_category(self, company_id: int, category_id: int) -> None:
        with self.db.cursor() as cursor:
            cursor.execute(
                """
                SELECT id
                FROM categories
                WHERE id = %(category_id)s
                  AND company_id = %(company_id)s
                  AND type = 'expense'
                  AND is_active = TRUE
                LIMIT 1
                """,
                {"category_id": category_id, "company_id": company_id},
            )
            if cursor.fetchone() is None:
                raise ExpenseCategoryNotFoundError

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
