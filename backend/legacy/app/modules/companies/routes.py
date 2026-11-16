from typing import Any

from fastapi import APIRouter, Depends, Response, status
from psycopg import Connection

from app.core.deps import get_current_user
from app.db.connection import get_db
from app.modules.auth.schemas import CurrentUser
from app.modules.companies.repository import CompanyRepository
from app.modules.companies.schemas import CompanyResponse, CompanyUpdate
from app.modules.companies.service import CompanyService


router = APIRouter(prefix="/companies", tags=["companies"])


@router.get("/me", response_model=CompanyResponse)
def get_current_company(
    current_user: CurrentUser = Depends(get_current_user),
    db: Connection[Any] = Depends(get_db),
) -> CompanyResponse:
    return CompanyService(CompanyRepository(db)).get_current_company(current_user)


@router.put("/me", response_model=CompanyResponse)
def update_current_company(
    payload: CompanyUpdate,
    current_user: CurrentUser = Depends(get_current_user),
    db: Connection[Any] = Depends(get_db),
) -> CompanyResponse:
    return CompanyService(CompanyRepository(db)).update_current_company(current_user, payload)


@router.delete("/me", status_code=status.HTTP_204_NO_CONTENT)
def deactivate_current_company(
    current_user: CurrentUser = Depends(get_current_user),
    db: Connection[Any] = Depends(get_db),
) -> Response:
    CompanyService(CompanyRepository(db)).deactivate_current_company(current_user)
    return Response(status_code=status.HTTP_204_NO_CONTENT)
