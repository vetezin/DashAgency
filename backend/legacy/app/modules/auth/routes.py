from typing import Any

from fastapi import APIRouter, Depends
from psycopg import Connection

from app.core.deps import get_current_user
from app.db.connection import get_db
from app.modules.auth.repository import AuthRepository
from app.modules.auth.schemas import (
    CurrentUser,
    LoginRequest,
    LoginResponse,
    RegisterCompanyRequest,
    RegisterCompanyResponse,
)
from app.modules.auth.service import AuthService


router = APIRouter(prefix="/auth", tags=["auth"])


@router.post("/login", response_model=LoginResponse)
def login(
    payload: LoginRequest,
    db: Connection[Any] = Depends(get_db),
) -> LoginResponse:
    service = AuthService(AuthRepository(db))
    return service.login(payload.identifier, payload.password)


@router.post("/register-company", response_model=RegisterCompanyResponse, status_code=201)
def register_company(
    payload: RegisterCompanyRequest,
    db: Connection[Any] = Depends(get_db),
) -> RegisterCompanyResponse:
    service = AuthService(AuthRepository(db))
    return service.register_company(payload)


@router.get("/me", response_model=CurrentUser)
def read_current_user(
    current_user: CurrentUser = Depends(get_current_user),
) -> CurrentUser:
    return current_user
