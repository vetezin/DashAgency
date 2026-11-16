import unittest

from pydantic import ValidationError

from app.modules.clients.schemas import ClientCreate, is_valid_cpf, is_valid_document


class ClientSchemaTests(unittest.TestCase):
    def test_normalizes_client_fields(self) -> None:
        client = ClientCreate(
            name="  Maria Souza  ",
            company_name="  Acme Ltda  ",
            document="529.982.247-25",
            email="MARIA@EXAMPLE.COM",
            phone="(11) 99999-9999",
            address="  Rua Um, 10  ",
            notes="  Cliente prioritario  ",
        )

        self.assertEqual(client.name, "Maria Souza")
        self.assertEqual(client.company_name, "Acme Ltda")
        self.assertEqual(client.document, "52998224725")
        self.assertEqual(str(client.email), "maria@example.com")
        self.assertEqual(client.phone, "11999999999")
        self.assertEqual(client.address, "Rua Um, 10")
        self.assertEqual(client.notes, "Cliente prioritario")

    def test_accepts_valid_cpf_and_cnpj(self) -> None:
        self.assertTrue(is_valid_cpf("52998224725"))
        self.assertTrue(is_valid_document("12345678000195"))

    def test_rejects_invalid_document(self) -> None:
        with self.assertRaises(ValidationError):
            ClientCreate(
                name="Maria Souza",
                company_name="Acme Ltda",
                document="111.111.111-11",
                email="maria@example.com",
                phone="(11) 99999-9999",
            )

    def test_rejects_invalid_phone(self) -> None:
        with self.assertRaises(ValidationError):
            ClientCreate(
                name="Maria Souza",
                company_name="Acme Ltda",
                document="529.982.247-25",
                email="maria@example.com",
                phone="9999-9999",
            )


if __name__ == "__main__":
    unittest.main()
