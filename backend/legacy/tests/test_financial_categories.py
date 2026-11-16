import unittest
from datetime import date
from decimal import Decimal

from pydantic import ValidationError

from app.modules.categories.schemas import CategoryCreate
from app.modules.expenses.schemas import ExpenseCreate
from app.modules.revenues.schemas import RevenueCreate


class FinancialCategorySchemaTests(unittest.TestCase):
    def test_normalizes_category_name(self) -> None:
        category = CategoryCreate(name="  Software  ", type="expense")

        self.assertEqual(category.name, "Software")
        self.assertTrue(category.is_active)

    def test_rejects_unknown_category_type(self) -> None:
        with self.assertRaises(ValidationError):
            CategoryCreate(name="Outros", type="other")

    def test_revenue_requires_category(self) -> None:
        with self.assertRaises(ValidationError):
            RevenueCreate(
                project_id=1,
                total_amount=Decimal("100.00"),
                due_date=date(2026, 7, 10),
                description="Receita sem categoria",
            )

    def test_expense_requires_category(self) -> None:
        with self.assertRaises(ValidationError):
            ExpenseCreate(
                project_id=1,
                total_amount=Decimal("100.00"),
                due_date=date(2026, 7, 10),
                description="Despesa sem categoria",
            )


if __name__ == "__main__":
    unittest.main()
