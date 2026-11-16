import unittest

from pydantic import ValidationError

from app.modules.auth.schemas import LoginRequest, RegisterCompanyRequest


class LoginRequestTests(unittest.TestCase):
    def test_accepts_username_and_short_existing_password(self) -> None:
        payload = LoginRequest(identifier=" Admin ", password="admin")

        self.assertEqual(payload.identifier, "admin")
        self.assertEqual(payload.password, "admin")

    def test_accepts_legacy_email_field(self) -> None:
        payload = LoginRequest(email="ADMIN@FINAGENCY.LOCAL", password="admin")

        self.assertEqual(payload.identifier, "admin@finagency.local")


class RegisterCompanyRequestTests(unittest.TestCase):
    def test_normalizes_username(self) -> None:
        payload = RegisterCompanyRequest(
            company_name="Empresa",
            user_name="Responsavel",
            username="Responsavel.Admin",
            email="responsavel@empresa.com",
            password="senha-segura",
        )

        self.assertEqual(payload.username, "responsavel.admin")

    def test_rejects_invalid_username(self) -> None:
        with self.assertRaises(ValidationError):
            RegisterCompanyRequest(
                company_name="Empresa",
                user_name="Responsavel",
                username="usuario com espaco",
                email="responsavel@empresa.com",
                password="senha-segura",
            )


if __name__ == "__main__":
    unittest.main()
