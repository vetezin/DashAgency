from typing import Any, Literal

from psycopg import Connection
from psycopg.errors import ForeignKeyViolation, UniqueViolation

from app.modules.clients.schemas import ClientCreate, ClientResponse, ClientUpdate


class ClientAlreadyExistsError(Exception):
    pass


class ClientHasDependenciesError(Exception):
    pass


CLIENT_FIELDS = """
    id, company_id, name, company_name, document, email, phone,
    address, notes, is_active, created_at, updated_at
"""


class ClientRepository:
    def __init__(self, db: Connection[Any]) -> None:
        self.db = db

    def list(
        self,
        company_id: int,
        search: str | None = None,
        status_filter: Literal["all", "active", "inactive"] = "all",
    ) -> list[ClientResponse]:
        conditions = ["company_id = %(company_id)s"]
        values: dict[str, object] = {"company_id": company_id}

        if search:
            conditions.append(
                """
                (
                    name ILIKE %(search)s
                    OR company_name ILIKE %(search)s
                    OR email ILIKE %(search)s
                    OR document ILIKE %(search_digits)s
                )
                """
            )
            values["search"] = f"%{search.strip()}%"
            values["search_digits"] = f"%{re_digits(search)}%"

        if status_filter != "all":
            conditions.append("is_active = %(is_active)s")
            values["is_active"] = status_filter == "active"

        query = f"""
            SELECT {CLIENT_FIELDS}
            FROM clients
            WHERE {" AND ".join(conditions)}
            ORDER BY name, id
        """
        with self.db.cursor() as cursor:
            cursor.execute(query, values)
            rows = cursor.fetchall()

        return [ClientResponse.model_validate(row) for row in rows]

    def find_by_id(self, company_id: int, client_id: int) -> ClientResponse | None:
        query = f"""
            SELECT {CLIENT_FIELDS}
            FROM clients
            WHERE id = %(client_id)s AND company_id = %(company_id)s
            LIMIT 1
        """
        with self.db.cursor() as cursor:
            cursor.execute(query, {"client_id": client_id, "company_id": company_id})
            row = cursor.fetchone()
        return ClientResponse.model_validate(row) if row else None

    def create(self, company_id: int, payload: ClientCreate) -> ClientResponse:
        query = f"""
            INSERT INTO clients (
                company_id, name, company_name, document, email, phone,
                address, notes, is_active
            )
            VALUES (
                %(company_id)s, %(name)s, %(company_name)s, %(document)s,
                %(email)s, %(phone)s, %(address)s, %(notes)s, %(is_active)s
            )
            RETURNING {CLIENT_FIELDS}
        """
        values = payload.model_dump(mode="json")
        values["company_id"] = company_id
        return self._write_one(query, values)

    def update(self, company_id: int, client_id: int, payload: ClientUpdate) -> ClientResponse | None:
        query = f"""
            UPDATE clients
            SET
                name = %(name)s,
                company_name = %(company_name)s,
                document = %(document)s,
                email = %(email)s,
                phone = %(phone)s,
                address = %(address)s,
                notes = %(notes)s,
                is_active = %(is_active)s,
                updated_at = NOW()
            WHERE id = %(client_id)s AND company_id = %(company_id)s
            RETURNING {CLIENT_FIELDS}
        """
        values = payload.model_dump(mode="json")
        values.update({"company_id": company_id, "client_id": client_id})
        return self._write_one(query, values, allow_missing=True)

    def update_status(self, company_id: int, client_id: int, is_active: bool) -> ClientResponse | None:
        query = f"""
            UPDATE clients
            SET is_active = %(is_active)s, updated_at = NOW()
            WHERE id = %(client_id)s AND company_id = %(company_id)s
            RETURNING {CLIENT_FIELDS}
        """
        return self._write_one(
            query,
            {"company_id": company_id, "client_id": client_id, "is_active": is_active},
            allow_missing=True,
        )

    def delete(self, company_id: int, client_id: int) -> bool:
        try:
            with self.db.cursor() as cursor:
                cursor.execute(
                    """
                    DELETE FROM clients
                    WHERE id = %(client_id)s AND company_id = %(company_id)s
                    RETURNING id
                    """,
                    {"client_id": client_id, "company_id": company_id},
                )
                row = cursor.fetchone()
            self.db.commit()
            return row is not None
        except ForeignKeyViolation as exc:
            self.db.rollback()
            raise ClientHasDependenciesError from exc
        except Exception:
            self.db.rollback()
            raise

    def _write_one(
        self,
        query: str,
        values: dict[str, object],
        allow_missing: bool = False,
    ) -> ClientResponse | None:
        try:
            with self.db.cursor() as cursor:
                cursor.execute(query, values)
                row = cursor.fetchone()
            self.db.commit()
        except UniqueViolation as exc:
            self.db.rollback()
            raise ClientAlreadyExistsError from exc
        except Exception:
            self.db.rollback()
            raise

        if row is None and allow_missing:
            return None
        return ClientResponse.model_validate(row)


def re_digits(value: str) -> str:
    return "".join(character for character in value if character.isdigit())
