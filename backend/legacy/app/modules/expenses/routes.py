from typing import Any, Literal
from uuid import UUID

from fastapi import APIRouter, Depends, Query, Response, status
from psycopg import Connection

from app.core.deps import get_current_user
from app.db.connection import get_db
from app.modules.auth.schemas import CurrentUser
from app.modules.expenses.repository import ExpenseRepository
from app.modules.expenses.schemas import (
    ExpenseCreate,
    ExpenseResponse,
    ExpenseStatusUpdate,
    ExpenseUpdate,
)
from app.modules.expenses.service import ExpenseService


router = APIRouter(prefix="/expenses", tags=["expenses"])


@router.get("", response_model=list[ExpenseResponse])
def list_expenses(
    search: str | None = Query(default=None, max_length=120),
    status_filter: Literal["all", "paid", "pending", "cancelled"] = Query(default="all", alias="status"),
    project_id: int | None = Query(default=None),
    category_id: int | None = Query(default=None),
    current_user: CurrentUser = Depends(get_current_user),
    db: Connection[Any] = Depends(get_db),
) -> list[ExpenseResponse]:
    return ExpenseService(ExpenseRepository(db)).list_expenses(
        current_user,
        search,
        status_filter,
        project_id,
        category_id,
    )


@router.post("", response_model=list[ExpenseResponse], status_code=status.HTTP_201_CREATED)
def create_expense(
    payload: ExpenseCreate,
    current_user: CurrentUser = Depends(get_current_user),
    db: Connection[Any] = Depends(get_db),
) -> list[ExpenseResponse]:
    return ExpenseService(ExpenseRepository(db)).create_expense(current_user, payload)


@router.delete("/groups/{group_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_expense_group(
    group_id: UUID,
    current_user: CurrentUser = Depends(get_current_user),
    db: Connection[Any] = Depends(get_db),
) -> Response:
    ExpenseService(ExpenseRepository(db)).delete_group(current_user, group_id)
    return Response(status_code=status.HTTP_204_NO_CONTENT)


@router.get("/{expense_id}", response_model=ExpenseResponse)
def get_expense(
    expense_id: int,
    current_user: CurrentUser = Depends(get_current_user),
    db: Connection[Any] = Depends(get_db),
) -> ExpenseResponse:
    return ExpenseService(ExpenseRepository(db)).get_expense(current_user, expense_id)


@router.put("/{expense_id}", response_model=ExpenseResponse)
def update_expense(
    expense_id: int,
    payload: ExpenseUpdate,
    current_user: CurrentUser = Depends(get_current_user),
    db: Connection[Any] = Depends(get_db),
) -> ExpenseResponse:
    return ExpenseService(ExpenseRepository(db)).update_expense(current_user, expense_id, payload)


@router.patch("/{expense_id}/status", response_model=ExpenseResponse)
def update_expense_status(
    expense_id: int,
    payload: ExpenseStatusUpdate,
    current_user: CurrentUser = Depends(get_current_user),
    db: Connection[Any] = Depends(get_db),
) -> ExpenseResponse:
    return ExpenseService(ExpenseRepository(db)).update_status(current_user, expense_id, payload.status)
