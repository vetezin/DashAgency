from decimal import Decimal
from typing import Literal

from pydantic import BaseModel, Field, field_validator

from app.modules.shared.schemas import BaseEntity


ProjectStatus = Literal["planned", "active", "paused", "completed", "cancelled"]


class ProjectPayload(BaseModel):
    client_id: int
    name: str = Field(min_length=2, max_length=120)
    expected_revenue: Decimal = Field(default=Decimal("0"), ge=0, max_digits=12, decimal_places=2)
    expected_cost: Decimal = Field(default=Decimal("0"), ge=0, max_digits=12, decimal_places=2)
    status: ProjectStatus = "planned"
    description: str | None = Field(default=None, max_length=2000)

    @field_validator("name")
    @classmethod
    def strip_name(cls, value: str) -> str:
        return value.strip()

    @field_validator("description")
    @classmethod
    def normalize_description(cls, value: str | None) -> str | None:
        if value is None or not value.strip():
            return None
        return value.strip()


class ProjectCreate(ProjectPayload):
    pass


class ProjectUpdate(ProjectPayload):
    pass


class ProjectStatusUpdate(BaseModel):
    status: ProjectStatus


class ProjectResponse(BaseEntity):
    company_id: int
    client_id: int
    client_name: str
    client_company_name: str
    name: str
    expected_revenue: Decimal
    expected_cost: Decimal
    status: ProjectStatus
    description: str | None = None
