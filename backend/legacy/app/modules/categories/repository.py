from typing import Any, Literal

from psycopg import Connection
from psycopg.errors import ForeignKeyViolation, UniqueViolation

from app.modules.categories.schemas import CategoryCreate, CategoryResponse, CategoryUpdate


class CategoryAlreadyExistsError(Exception):
    pass


class CategoryHasDependenciesError(Exception):
    pass


class CategoryTypeInUseError(Exception):
    pass


CATEGORY_FIELDS = """
    c.id,
    c.company_id,
    c.name,
    c.type,
    c.is_active,
    c.created_at,
    c.updated_at,
    CASE
        WHEN c.type = 'revenue' THEN (SELECT COUNT(*) FROM revenues r WHERE r.category_id = c.id)
        ELSE (SELECT COUNT(*) FROM expenses e WHERE e.category_id = c.id)
    END AS transaction_count,
    CASE
        WHEN c.type = 'revenue' THEN COALESCE((SELECT SUM(r.amount) FROM revenues r WHERE r.category_id = c.id), 0)
        ELSE COALESCE((SELECT SUM(e.amount) FROM expenses e WHERE e.category_id = c.id), 0)
    END AS total_amount
"""


class CategoryRepository:
    def __init__(self, db: Connection[Any]) -> None:
        self.db = db

    def list(
        self,
        company_id: int,
        search: str | None = None,
        category_type: Literal["all", "revenue", "expense"] = "all",
        status_filter: Literal["all", "active", "inactive"] = "all",
    ) -> list[CategoryResponse]:
        conditions = ["c.company_id = %(company_id)s"]
        values: dict[str, object] = {"company_id": company_id}
        if search:
            conditions.append("c.name ILIKE %(search)s")
            values["search"] = f"%{search.strip()}%"
        if category_type != "all":
            conditions.append("c.type = %(type)s")
            values["type"] = category_type
        if status_filter != "all":
            conditions.append("c.is_active = %(is_active)s")
            values["is_active"] = status_filter == "active"

        with self.db.cursor() as cursor:
            cursor.execute(
                f"""
                SELECT {CATEGORY_FIELDS}
                FROM categories c
                WHERE {" AND ".join(conditions)}
                ORDER BY c.type, c.name, c.id
                """,
                values,
            )
            rows = cursor.fetchall()
        return [CategoryResponse.model_validate(row) for row in rows]

    def find_by_id(self, company_id: int, category_id: int) -> CategoryResponse | None:
        with self.db.cursor() as cursor:
            cursor.execute(
                f"""
                SELECT {CATEGORY_FIELDS}
                FROM categories c
                WHERE c.id = %(category_id)s AND c.company_id = %(company_id)s
                LIMIT 1
                """,
                {"category_id": category_id, "company_id": company_id},
            )
            row = cursor.fetchone()
        return CategoryResponse.model_validate(row) if row else None

    def create(self, company_id: int, payload: CategoryCreate) -> CategoryResponse:
        category_id = self._write_id(
            """
            INSERT INTO categories (company_id, name, type, is_active)
            VALUES (%(company_id)s, %(name)s, %(type)s, %(is_active)s)
            RETURNING id
            """,
            {"company_id": company_id, **payload.model_dump(mode="json")},
        )
        category = self.find_by_id(company_id, category_id)
        if category is None:
            raise RuntimeError("Categoria criada nao foi encontrada.")
        return category

    def update(
        self,
        company_id: int,
        category_id: int,
        payload: CategoryUpdate,
    ) -> CategoryResponse | None:
        current = self.find_by_id(company_id, category_id)
        if current is None:
            return None
        if current.type != payload.type and current.transaction_count > 0:
            raise CategoryTypeInUseError

        updated_id = self._write_id(
            """
            UPDATE categories
            SET name = %(name)s, type = %(type)s, is_active = %(is_active)s, updated_at = NOW()
            WHERE id = %(category_id)s AND company_id = %(company_id)s
            RETURNING id
            """,
            {
                "company_id": company_id,
                "category_id": category_id,
                **payload.model_dump(mode="json"),
            },
        )
        return self.find_by_id(company_id, updated_id)

    def update_status(self, company_id: int, category_id: int, is_active: bool) -> CategoryResponse | None:
        updated_id = self._write_id(
            """
            UPDATE categories
            SET is_active = %(is_active)s, updated_at = NOW()
            WHERE id = %(category_id)s AND company_id = %(company_id)s
            RETURNING id
            """,
            {"company_id": company_id, "category_id": category_id, "is_active": is_active},
            allow_missing=True,
        )
        return self.find_by_id(company_id, updated_id) if updated_id is not None else None

    def delete(self, company_id: int, category_id: int) -> bool:
        try:
            with self.db.cursor() as cursor:
                cursor.execute(
                    """
                    DELETE FROM categories
                    WHERE id = %(category_id)s AND company_id = %(company_id)s
                    RETURNING id
                    """,
                    {"category_id": category_id, "company_id": company_id},
                )
                row = cursor.fetchone()
            self.db.commit()
            return row is not None
        except ForeignKeyViolation as exc:
            self.db.rollback()
            raise CategoryHasDependenciesError from exc
        except Exception:
            self.db.rollback()
            raise

    def _write_id(
        self,
        query: str,
        values: dict[str, object],
        allow_missing: bool = False,
    ) -> int | None:
        try:
            with self.db.cursor() as cursor:
                cursor.execute(query, values)
                row = cursor.fetchone()
            self.db.commit()
        except UniqueViolation as exc:
            self.db.rollback()
            raise CategoryAlreadyExistsError from exc
        except Exception:
            self.db.rollback()
            raise
        if row is None and allow_missing:
            return None
        return int(row["id"])
