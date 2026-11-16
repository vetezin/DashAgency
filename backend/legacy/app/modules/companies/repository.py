from typing import Any

from psycopg import Connection
from psycopg.errors import UniqueViolation

from app.modules.companies.schemas import CompanyResponse, CompanyUpdate


class CompanyCnpjAlreadyExistsError(Exception):
    pass


class CompanyRepository:
    def __init__(self, db: Connection[Any]) -> None:
        self.db = db

    def find_by_id(self, company_id: int) -> CompanyResponse | None:
        query = """
            SELECT
                id,
                name,
                status,
                cnpj,
                email,
                phone,
                address,
                website,
                timezone,
                created_at,
                updated_at
            FROM companies
            WHERE id = %(company_id)s
            LIMIT 1
        """
        with self.db.cursor() as cursor:
            cursor.execute(query, {"company_id": company_id})
            row = cursor.fetchone()

        return CompanyResponse.model_validate(row) if row else None

    def update(self, company_id: int, payload: CompanyUpdate) -> CompanyResponse:
        query = """
            UPDATE companies
            SET
                name = %(name)s,
                cnpj = %(cnpj)s,
                email = %(email)s,
                phone = %(phone)s,
                address = %(address)s,
                website = %(website)s,
                timezone = %(timezone)s,
                updated_at = NOW()
            WHERE id = %(company_id)s
            RETURNING
                id,
                name,
                status,
                cnpj,
                email,
                phone,
                address,
                website,
                timezone,
                created_at,
                updated_at
        """
        values = payload.model_dump(mode="json")
        values["company_id"] = company_id

        try:
            with self.db.cursor() as cursor:
                cursor.execute(query, values)
                row = cursor.fetchone()
            self.db.commit()
        except UniqueViolation as exc:
            self.db.rollback()
            raise CompanyCnpjAlreadyExistsError from exc
        except Exception:
            self.db.rollback()
            raise

        return CompanyResponse.model_validate(row)

    def deactivate(self, company_id: int) -> bool:
        try:
            with self.db.cursor() as cursor:
                cursor.execute(
                    """
                    UPDATE companies
                    SET status = 'inactive', updated_at = NOW()
                    WHERE id = %(company_id)s
                      AND status <> 'inactive'
                    RETURNING id
                    """,
                    {"company_id": company_id},
                )
                company = cursor.fetchone()

                if company is None:
                    self.db.rollback()
                    return False

                cursor.execute(
                    """
                    UPDATE users
                    SET is_active = FALSE, updated_at = NOW()
                    WHERE company_id = %(company_id)s
                    """,
                    {"company_id": company_id},
                )

            self.db.commit()
            return True
        except Exception:
            self.db.rollback()
            raise
