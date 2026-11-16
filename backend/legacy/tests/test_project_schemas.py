import unittest
from decimal import Decimal

from pydantic import ValidationError

from app.modules.projects.schemas import ProjectCreate


class ProjectSchemaTests(unittest.TestCase):
    def test_normalizes_project_fields(self) -> None:
        project = ProjectCreate(
            client_id=1,
            name="  Campanha Institucional  ",
            expected_revenue="15000.50",
            expected_cost="4000.25",
            status="active",
            description="  Projeto anual  ",
        )

        self.assertEqual(project.name, "Campanha Institucional")
        self.assertEqual(project.expected_revenue, Decimal("15000.50"))
        self.assertEqual(project.expected_cost, Decimal("4000.25"))
        self.assertEqual(project.description, "Projeto anual")

    def test_rejects_negative_values(self) -> None:
        with self.assertRaises(ValidationError):
            ProjectCreate(
                client_id=1,
                name="Projeto Teste",
                expected_revenue="-1",
                expected_cost="0",
            )

    def test_rejects_unknown_status(self) -> None:
        with self.assertRaises(ValidationError):
            ProjectCreate(
                client_id=1,
                name="Projeto Teste",
                status="unknown",
            )

    def test_normalizes_empty_description(self) -> None:
        project = ProjectCreate(client_id=1, name="Projeto Teste", description="  ")
        self.assertIsNone(project.description)


if __name__ == "__main__":
    unittest.main()
