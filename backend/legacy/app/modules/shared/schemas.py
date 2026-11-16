from datetime import datetime
from decimal import Decimal

from pydantic import BaseModel


class FinancialSummary(BaseModel):
    month: str
    revenue_total: Decimal
    expense_total: Decimal
    profit_total: Decimal
    profit_margin: Decimal


class ProjectMetric(BaseModel):
    project_name: str
    profit_total: Decimal


class CategoryMetric(BaseModel):
    category_name: str
    expense_total: Decimal


class ClientMetric(BaseModel):
    client_name: str
    revenue_total: Decimal


class MonthComparison(BaseModel):
    current_month: str
    previous_month: str
    current_revenue: Decimal
    previous_revenue: Decimal


class BaseEntity(BaseModel):
    id: int
    created_at: datetime | None = None
    updated_at: datetime | None = None
