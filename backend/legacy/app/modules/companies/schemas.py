import re
from typing import Literal

from pydantic import BaseModel, EmailStr, Field, field_validator

from app.modules.shared.schemas import BaseEntity


class CompanyCreate(BaseModel):
    name: str = Field(min_length=2, max_length=120)


def is_valid_cnpj(value: str) -> bool:
    if len(value) != 14 or value == value[0] * 14:
        return False

    def calculate_digit(numbers: str, weights: list[int]) -> str:
        total = sum(int(number) * weight for number, weight in zip(numbers, weights, strict=True))
        remainder = total % 11
        return "0" if remainder < 2 else str(11 - remainder)

    first_digit = calculate_digit(value[:12], [5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2])
    second_digit = calculate_digit(value[:12] + first_digit, [6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2])
    return value[-2:] == first_digit + second_digit


class CompanyUpdate(BaseModel):
    name: str = Field(min_length=2, max_length=120)
    cnpj: str
    email: EmailStr
    phone: str
    address: str = Field(min_length=5, max_length=255)
    website: str | None = Field(default=None, max_length=255)
    timezone: Literal[
        "America/Sao_Paulo",
        "America/Recife",
        "America/Fortaleza",
        "America/Manaus",
        "America/Cuiaba",
        "America/Rio_Branco",
    ]

    @field_validator("name", "address", "timezone")
    @classmethod
    def strip_required_text(cls, value: str) -> str:
        return value.strip()

    @field_validator("cnpj")
    @classmethod
    def validate_cnpj(cls, value: str) -> str:
        normalized = re.sub(r"\D", "", value)
        if not is_valid_cnpj(normalized):
            raise ValueError("CNPJ invalido.")
        return normalized

    @field_validator("phone")
    @classmethod
    def validate_phone(cls, value: str) -> str:
        normalized = re.sub(r"\D", "", value)
        if len(normalized) not in (10, 11):
            raise ValueError("Telefone deve conter DDD e 8 ou 9 digitos.")
        return normalized

    @field_validator("website")
    @classmethod
    def normalize_website(cls, value: str | None) -> str | None:
        if value is None or not value.strip():
            return None

        normalized = value.strip()
        if not normalized.startswith(("http://", "https://")):
            normalized = f"https://{normalized}"

        if not re.match(r"^https?://[^.\s]+\.[^\s]+$", normalized, re.IGNORECASE):
            raise ValueError("Website invalido.")
        return normalized


class CompanyResponse(BaseEntity):
    name: str
    status: str
    cnpj: str | None = None
    email: EmailStr | None = None
    phone: str | None = None
    address: str | None = None
    website: str | None = None
    timezone: str
