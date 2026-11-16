import unittest
from datetime import date
from decimal import Decimal

from app.modules.shared.installments import add_months, split_amount


class ExpenseInstallmentTests(unittest.TestCase):
    def test_five_installments_from_july_end_in_november(self) -> None:
        dates = [add_months(date(2026, 7, 10), index) for index in range(5)]

        self.assertEqual(dates[-1], date(2026, 11, 10))

    def test_month_end_is_adjusted_safely(self) -> None:
        self.assertEqual(add_months(date(2026, 1, 31), 1), date(2026, 2, 28))

    def test_splits_total_without_losing_cents(self) -> None:
        amounts = split_amount(Decimal("100.00"), 3)

        self.assertEqual(amounts, [Decimal("33.34"), Decimal("33.33"), Decimal("33.33")])
        self.assertEqual(sum(amounts), Decimal("100.00"))

    def test_splits_ten_thousand_into_five_equal_installments(self) -> None:
        self.assertEqual(split_amount(Decimal("10000.00"), 5), [Decimal("2000.00")] * 5)


if __name__ == "__main__":
    unittest.main()
