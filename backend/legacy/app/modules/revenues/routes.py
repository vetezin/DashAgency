from typing import Any, Literal
from uuid import UUID

from fastapi import APIRouter, Depends, Query, Response, status
from psycopg import Connection

from app.core.deps import get_current_user
from app.db.connection import get_db
from app.modules.auth.schemas import CurrentUser
from app.modules.revenues.repository import RevenueRepository
from app.modules.revenues.schemas import (
    RevenueCreate,
    RevenueResponse,
    RevenueStatusUpdate,
    RevenueUpdate,
)
from app.modules.revenues.service import RevenueService


router = APIRouter(prefix="/revenues", tags=["revenues"])


@router.get("", response_model=list[RevenueResponse])
def list_revenues(
    search: str | None = Query(default=None, max_length=120),
    status_filter: Literal["all", "received", "pending", "cancelled"] = Query(default="all", alias="status"),
    project_id: int | None = Query(default=None),
    category_id: int | None = Query(default=None),
    current_user: CurrentUser = Depends(get_current_user),
    db: Connection[Any] = Depends(get_db),
) -> list[RevenueResponse]:
    return RevenueService(RevenueRepository(db)).list_revenues(
        current_user,
        search,
        status_filter,
        project_id,
        category_id,
    )


@router.post("", response_model=list[RevenueResponse], status_code=status.HTTP_201_CREATED)
def create_revenue(
    payload: RevenueCreate,
    current_user: CurrentUser = Depends(get_current_user),
    db: Connection[Any] = Depends(get_db),
) -> list[RevenueResponse]:
    return RevenueService(RevenueRepository(db)).create_revenue(current_user, payload)


@router.delete("/groups/{group_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_revenue_group(
    group_id: UUID,
    current_user: CurrentUser = Depends(get_current_user),
    db: Connection[Any] = Depends(get_db),
) -> Response:
    RevenueService(RevenueRepository(db)).delete_group(current_user, group_id)
    return Response(status_code=status.HTTP_204_NO_CONTENT)


@router.get("/{revenue_id}", response_model=RevenueResponse)
def get_revenue(
    revenue_id: int,
    current_user: CurrentUser = Depends(get_current_user),
    db: Connection[Any] = Depends(get_db),
) -> RevenueResponse:
    return RevenueService(RevenueRepository(db)).get_revenue(current_user, revenue_id)


@router.put("/{revenue_id}", response_model=RevenueResponse)
def update_revenue(
    revenue_id: int,
    payload: RevenueUpdate,
    current_user: CurrentUser = Depends(get_current_user),
    db: Connection[Any] = Depends(get_db),
) -> RevenueResponse:
    return RevenueService(RevenueRepository(db)).update_revenue(current_user, revenue_id, payload)


@router.patch("/{revenue_id}/status", response_model=RevenueResponse)
def update_revenue_status(
    revenue_id: int,
    payload: RevenueStatusUpdate,
    current_user: CurrentUser = Depends(get_current_user),
    db: Connection[Any] = Depends(get_db),
) -> RevenueResponse:
    return RevenueService(RevenueRepository(db)).update_status(current_user, revenue_id, payload.status)
