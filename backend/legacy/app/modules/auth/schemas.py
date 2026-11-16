from datetime import datetime

from pydantic import BaseModel, EmailStr, Field, field_validator, model_validator


class LoginRequest(BaseModel):
    identifier: str = Field(min_length=3, max_length=255)
    password: str = Field(min_length=1, max_length=128)

    @model_validator(mode="before")
    @classmethod
    def accept_legacy_email_field(cls, value: object) -> object:
        if isinstance(value, dict) and "identifier" not in value and "email" in value:
            return {**value, "identifier": value["email"]}
        return value

    @field_validator("identifier")
    @classmethod
    def normalize_identifier(cls, value: str) -> str:
        return value.strip().lower()


class TokenResponse(BaseModel):
    access_token: str
    token_type: str = "bearer"


class RegisterCompanyRequest(BaseModel):
    company_name: str = Field(min_length=2, max_length=120)
    user_name: str = Field(min_length=2, max_length=120)
    username: str = Field(min_length=3, max_length=30, pattern=r"^[a-zA-Z0-9._-]+$")
    email: EmailStr
    password: str = Field(min_length=8, max_length=128)

    @field_validator("username")
    @classmethod
    def normalize_username(cls, value: str) -> str:
        return value.lower()


class CompanyContext(BaseModel):
    id: int
    name: str
    status: str


class SubscriptionContext(BaseModel):
    id: int
    status: str
    plan_id: int
    plan_code: str
    plan_name: str
    expires_at: datetime | None = None
    access_active: bool


class UserAuthContextRecord(BaseModel):
    id: int
    company_id: int
    company_name: str
    company_status: str
    name: str
    username: str
    email: EmailStr
    password_hash: str
    is_active: bool
    role: str
    subscription_id: int | None = None
    subscription_status: str | None = None
    subscription_expires_at: datetime | None = None
    plan_id: int | None = None
    plan_code: str | None = None
    plan_name: str | None = None


class CurrentUser(BaseModel):
    id: int
    name: str
    username: str
    email: EmailStr
    is_active: bool
    role: str
    company: CompanyContext
    subscription: SubscriptionContext | None = None


class RegisterCompanyResponse(BaseModel):
    company_id: int
    user_id: int
    subscription_id: int
    status: str
    message: str


class LoginResponse(TokenResponse):
    user: CurrentUser
