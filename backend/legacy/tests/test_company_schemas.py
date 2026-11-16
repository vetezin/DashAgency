import unittest

from fastapi import HTTPException
from pydantic import ValidationError

from app.modules.auth.schemas import CompanyContext, CurrentUser
from app.modules.companies.schemas import CompanyUpdate, is_valid_cnpj
from app.modules.companies.service import CompanyService


class CompanySchemaTests(unittest.TestCase):
    def test_normalizes_company_fields(self) -> None:
        company = CompanyUpdate(
            name="  Agencia Teste  ",
            cnpj="12.345.678/0001-95",
            email="contato@empresa.com",
            phone="(11) 99999-9999",
            address="  Rua de Teste, 100  ",
            website="empresa.com.br",
            timezone="America/Sao_Paulo",
        )

        self.assertEqual(company.name, "Agencia Teste")
        self.assertEqual(company.cnpj, "12345678000195")
        self.assertEqual(company.phone, "11999999999")
        self.assertEqual(company.address, "Rua de Teste, 100")
        self.assertEqual(company.website, "https://empresa.com.br")

    def test_rejects_invalid_cnpj(self) -> None:
        self.assertFalse(is_valid_cnpj("11111111111111"))

        with self.assertRaises(ValidationError):
            CompanyUpdate(
                name="Agencia Teste",
                cnpj="11.111.111/1111-11",
                email="contato@empresa.com",
                phone="(11) 99999-9999",
                address="Rua de Teste, 100",
                timezone="America/Sao_Paulo",
            )


class CompanyDeactivationTests(unittest.TestCase):
    def build_user(self, role: str) -> CurrentUser:
        return CurrentUser(
            id=1,
            name="Usuario Teste",
            username="usuario.teste",
            email="usuario@empresa.com",
            is_active=True,
            role=role,
            company=CompanyContext(id=1, name="Empresa Teste", status="active"),
            subscription=None,
        )

    def test_only_owner_can_deactivate_company(self) -> None:
        class RepositoryStub:
            called = False

            def deactivate(self, company_id: int) -> bool:
                self.called = True
                return True

        repository = RepositoryStub()
        service = CompanyService(repository)  # type: ignore[arg-type]

        with self.assertRaises(HTTPException) as context:
            service.deactivate_current_company(self.build_user("admin"))

        self.assertEqual(context.exception.status_code, 403)
        self.assertFalse(repository.called)

    def test_owner_can_deactivate_company(self) -> None:
        class RepositoryStub:
            called = False

            def deactivate(self, company_id: int) -> bool:
                self.called = company_id == 1
                return True

        repository = RepositoryStub()
        CompanyService(repository).deactivate_current_company(self.build_user("owner"))  # type: ignore[arg-type]
        self.assertTrue(repository.called)


if __name__ == "__main__":
    unittest.main()
