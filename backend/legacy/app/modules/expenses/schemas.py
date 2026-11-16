from datetime import date
from decimal import Decimal
from typing import Literal
from uuid import UUID

from pydantic import BaseModel, Field, field_validator

from app.modules.shared.schemas import BaseEntity


ExpenseStatus = Literal["paid", "pending", "cancelled"]


class ExpenseCreate(BaseModel):
    project_id: int
    category_id: int
    total_amount: Decimal = Field(gt=0, max_digits=12, decimal_places=2)
    due_date: date
    installment_count: int = Field(default=1, ge=1, le=60)
    status: ExpenseStatus = "pending"
    description: str = Field(min_length=2, max_length=255)

    @field_validator("description")
    @classmethod
    def strip_description(cls, value: str) -> str:
        return value.strip()


class ExpenseUpdate(BaseModel):
    project_id: int
    category_id: int
    amount: Decimal = Field(gt=0)
    due_date: date
    status: ExpenseStatus
    description: str = Field(min_length=2, max_length=255)

    @field_validator("description")
    @classmethod
    def strip_description(cls, value: str) -> str:
        return value.strip()


class ExpenseStatusUpdate(BaseModel):
    status: ExpenseStatus


class ExpenseResponse(BaseEntity):
    company_id: int
    project_id: int
    project_name: str
    category_id: int
    category_name: str
    amount: Decimal
    total_amount: Decimal
    due_date: date
    status: ExpenseStatus
    description: str
    installment_group_id: UUID
    installment_number: int
    installment_count: int
