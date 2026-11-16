from decimal import Decimal
from typing import Literal

from pydantic import BaseModel, Field, field_validator

from app.modules.shared.schemas import BaseEntity


CategoryType = Literal["revenue", "expense"]


class CategoryPayload(BaseModel):
    name: str = Field(min_length=2, max_length=80)
    type: CategoryType
    is_active: bool = True

    @field_validator("name")
    @classmethod
    def strip_name(cls, value: str) -> str:
        return value.strip()


class CategoryCreate(CategoryPayload):
    pass


class CategoryUpdate(CategoryPayload):
    pass


class CategoryStatusUpdate(BaseModel):
    is_active: bool


class CategoryResponse(BaseEntity):
    company_id: int
    name: str
    type: CategoryType
    is_active: bool
    transaction_count: int = 0
    total_amount: Decimal = Decimal("0")
