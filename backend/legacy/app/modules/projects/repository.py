from typing import Any, Literal

from psycopg import Connection
from psycopg.errors import ForeignKeyViolation, UniqueViolation

from app.modules.projects.schemas import ProjectCreate, ProjectResponse, ProjectUpdate


class ProjectAlreadyExistsError(Exception):
    pass


class ProjectHasDependenciesError(Exception):
    pass


class ProjectClientNotFoundError(Exception):
    pass


PROJECT_FIELDS = """
    p.id,
    p.company_id,
    p.client_id,
    c.name AS client_name,
    c.company_name AS client_company_name,
    p.name,
    p.expected_revenue,
    p.expected_cost,
    p.status,
    p.description,
    p.created_at,
    p.updated_at
"""


class ProjectRepository:
    def __init__(self, db: Connection[Any]) -> None:
        self.db = db

    def list(
        self,
        company_id: int,
        search: str | None = None,
        status_filter: str = "all",
    ) -> list[ProjectResponse]:
        conditions = ["p.company_id = %(company_id)s"]
        values: dict[str, object] = {"company_id": company_id}

        if search:
            conditions.append(
                "(p.name ILIKE %(search)s OR c.name ILIKE %(search)s OR c.company_name ILIKE %(search)s)"
            )
            values["search"] = f"%{search.strip()}%"

        if status_filter != "all":
            conditions.append("p.status = %(status)s")
            values["status"] = status_filter

        query = f"""
            SELECT {PROJECT_FIELDS}
            FROM projects p
            JOIN clients c ON c.id = p.client_id AND c.company_id = p.company_id
            WHERE {" AND ".join(conditions)}
            ORDER BY p.name, p.id
        """
        with self.db.cursor() as cursor:
            cursor.execute(query, values)
            rows = cursor.fetchall()
        return [ProjectResponse.model_validate(row) for row in rows]

    def find_by_id(self, company_id: int, project_id: int) -> ProjectResponse | None:
        query = f"""
            SELECT {PROJECT_FIELDS}
            FROM projects p
            JOIN clients c ON c.id = p.client_id AND c.company_id = p.company_id
            WHERE p.id = %(project_id)s AND p.company_id = %(company_id)s
            LIMIT 1
        """
        with self.db.cursor() as cursor:
            cursor.execute(query, {"project_id": project_id, "company_id": company_id})
            row = cursor.fetchone()
        return ProjectResponse.model_validate(row) if row else None

    def create(self, company_id: int, payload: ProjectCreate) -> ProjectResponse:
        self._ensure_client(company_id, payload.client_id)
        query = """
            INSERT INTO projects (
                company_id, client_id, name, expected_revenue,
                expected_cost, status, description
            )
            VALUES (
                %(company_id)s, %(client_id)s, %(name)s, %(expected_revenue)s,
                %(expected_cost)s, %(status)s, %(description)s
            )
            RETURNING id
        """
        values = payload.model_dump(mode="json")
        values["company_id"] = company_id
        project_id = self._write_id(query, values)
        project = self.find_by_id(company_id, project_id)
        if project is None:
            raise RuntimeError("Projeto criado, mas nao encontrado.")
        return project

    def update(self, company_id: int, project_id: int, payload: ProjectUpdate) -> ProjectResponse | None:
        self._ensure_client(company_id, payload.client_id)
        query = """
            UPDATE projects
            SET
                client_id = %(client_id)s,
                name = %(name)s,
                expected_revenue = %(expected_revenue)s,
                expected_cost = %(expected_cost)s,
                status = %(status)s,
                description = %(description)s,
                updated_at = NOW()
            WHERE id = %(project_id)s AND company_id = %(company_id)s
            RETURNING id
        """
        values = payload.model_dump(mode="json")
        values.update({"company_id": company_id, "project_id": project_id})
        updated_id = self._write_id(query, values, allow_missing=True)
        return self.find_by_id(company_id, updated_id) if updated_id is not None else None

    def update_status(self, company_id: int, project_id: int, project_status: str) -> ProjectResponse | None:
        query = """
            UPDATE projects
            SET status = %(status)s, updated_at = NOW()
            WHERE id = %(project_id)s AND company_id = %(company_id)s
            RETURNING id
        """
        updated_id = self._write_id(
            query,
            {"company_id": company_id, "project_id": project_id, "status": project_status},
            allow_missing=True,
        )
        return self.find_by_id(company_id, updated_id) if updated_id is not None else None

    def delete(self, company_id: int, project_id: int) -> bool:
        try:
            with self.db.cursor() as cursor:
                cursor.execute(
                    """
                    DELETE FROM projects
                    WHERE id = %(project_id)s AND company_id = %(company_id)s
                    RETURNING id
                    """,
                    {"project_id": project_id, "company_id": company_id},
                )
                row = cursor.fetchone()
            self.db.commit()
            return row is not None
        except ForeignKeyViolation as exc:
            self.db.rollback()
            raise ProjectHasDependenciesError from exc
        except Exception:
            self.db.rollback()
            raise

    def _ensure_client(self, company_id: int, client_id: int) -> None:
        with self.db.cursor() as cursor:
            cursor.execute(
                """
                SELECT id
                FROM clients
                WHERE id = %(client_id)s AND company_id = %(company_id)s
                LIMIT 1
                """,
                {"client_id": client_id, "company_id": company_id},
            )
            if cursor.fetchone() is None:
                raise ProjectClientNotFoundError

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
            if row is None and allow_missing:
                self.db.rollback()
                return None
            self.db.commit()
        except UniqueViolation as exc:
            self.db.rollback()
            raise ProjectAlreadyExistsError from exc
        except Exception:
            self.db.rollback()
            raise
        return int(row["id"])
