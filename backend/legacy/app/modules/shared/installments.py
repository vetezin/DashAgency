import calendar
from datetime import date
from decimal import Decimal, ROUND_DOWN


def add_months(base_date: date, months: int) -> date:
    month_index = base_date.month - 1 + months
    year = base_date.year + month_index // 12
    month = month_index % 12 + 1
    day = min(base_date.day, calendar.monthrange(year, month)[1])
    return date(year, month, day)


def split_amount(total: Decimal, installment_count: int) -> list[Decimal]:
    cent = Decimal("0.01")
    base_amount = (total / installment_count).quantize(cent, rounding=ROUND_DOWN)
    remaining_cents = int(((total - base_amount * installment_count) / cent).to_integral_value())
    return [
        base_amount + (cent if index < remaining_cents else Decimal("0"))
        for index in range(installment_count)
    ]
