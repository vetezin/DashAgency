import re

from pydantic import BaseModel, EmailStr, Field, field_validator

from app.modules.companies.schemas import is_valid_cnpj
from app.modules.shared.schemas import BaseEntity


def is_valid_cpf(value: str) -> bool:
    if len(value) != 11 or value == value[0] * 11:
        return False

    def calculate_digit(numbers: str, weight: int) -> str:
        total = sum(int(number) * factor for number, factor in zip(numbers, range(weight, 1, -1), strict=True))
        remainder = (total * 10) % 11
        return "0" if remainder == 10 else str(remainder)

    first_digit = calculate_digit(value[:9], 10)
    second_digit = calculate_digit(value[:9] + first_digit, 11)
    return value[-2:] == first_digit + second_digit


def is_valid_document(value: str) -> bool:
    return is_valid_cpf(value) if len(value) == 11 else is_valid_cnpj(value)


class ClientPayload(BaseModel):
    name: str = Field(min_length=2, max_length=120)
    company_name: str = Field(min_length=2, max_length=120)
    document: str
    email: EmailStr
    phone: str
    address: str | None = Field(default=None, max_length=255)
    notes: str | None = Field(default=None, max_length=2000)
    is_active: bool = True

    @field_validator("name", "company_name")
    @classmethod
    def strip_required_text(cls, value: str) -> str:
        return value.strip()

    @field_validator("document")
    @classmethod
    def validate_document(cls, value: str) -> str:
        normalized = re.sub(r"\D", "", value)
        if not is_valid_document(normalized):
            raise ValueError("CPF ou CNPJ invalido.")
        return normalized

    @field_validator("phone")
    @classmethod
    def validate_phone(cls, value: str) -> str:
        normalized = re.sub(r"\D", "", value)
        if len(normalized) not in (10, 11):
            raise ValueError("Telefone deve conter DDD e 8 ou 9 digitos.")
        return normalized

    @field_validator("email")
    @classmethod
    def normalize_email(cls, value: EmailStr) -> str:
        return str(value).lower()

    @field_validator("address", "notes")
    @classmethod
    def normalize_optional_text(cls, value: str | None) -> str | None:
        if value is None or not value.strip():
            return None
        return value.strip()


class ClientCreate(ClientPayload):
    pass


class ClientUpdate(ClientPayload):
    pass


class ClientStatusUpdate(BaseModel):
    is_active: bool


class ClientResponse(BaseEntity):
    company_id: int
    name: str
    company_name: str
    document: str
    email: EmailStr
    phone: str
    address: str | None = None
    notes: str | None = None
    is_active: bool
