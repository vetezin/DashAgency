from typing import Any, Literal

from fastapi import APIRouter, Depends, Query, Response, status
from psycopg import Connection

from app.core.deps import get_current_user
from app.db.connection import get_db
from app.modules.auth.schemas import CurrentUser
from app.modules.categories.repository import CategoryRepository
from app.modules.categories.schemas import (
    CategoryCreate,
    CategoryResponse,
    CategoryStatusUpdate,
    CategoryUpdate,
)
from app.modules.categories.service import CategoryService


router = APIRouter(prefix="/categories", tags=["categories"])


@router.get("", response_model=list[CategoryResponse])
def list_categories(
    search: str | None = Query(default=None, max_length=80),
    category_type: Literal["all", "revenue", "expense"] = Query(default="all", alias="type"),
    status_filter: Literal["all", "active", "inactive"] = Query(default="all", alias="status"),
    current_user: CurrentUser = Depends(get_current_user),
    db: Connection[Any] = Depends(get_db),
) -> list[CategoryResponse]:
    return CategoryService(CategoryRepository(db)).list_categories(
        current_user,
        search,
        category_type,
        status_filter,
    )


@router.post("", response_model=CategoryResponse, status_code=status.HTTP_201_CREATED)
def create_category(
    payload: CategoryCreate,
    current_user: CurrentUser = Depends(get_current_user),
    db: Connection[Any] = Depends(get_db),
) -> CategoryResponse:
    return CategoryService(CategoryRepository(db)).create_category(current_user, payload)


@router.get("/{category_id}", response_model=CategoryResponse)
def get_category(
    category_id: int,
    current_user: CurrentUser = Depends(get_current_user),
    db: Connection[Any] = Depends(get_db),
) -> CategoryResponse:
    return CategoryService(CategoryRepository(db)).get_category(current_user, category_id)


@router.put("/{category_id}", response_model=CategoryResponse)
def update_category(
    category_id: int,
    payload: CategoryUpdate,
    current_user: CurrentUser = Depends(get_current_user),
    db: Connection[Any] = Depends(get_db),
) -> CategoryResponse:
    return CategoryService(CategoryRepository(db)).update_category(current_user, category_id, payload)


@router.patch("/{category_id}/status", response_model=CategoryResponse)
def update_category_status(
    category_id: int,
    payload: CategoryStatusUpdate,
    current_user: CurrentUser = Depends(get_current_user),
    db: Connection[Any] = Depends(get_db),
) -> CategoryResponse:
    return CategoryService(CategoryRepository(db)).update_status(current_user, category_id, payload.is_active)


@router.delete("/{category_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_category(
    category_id: int,
    current_user: CurrentUser = Depends(get_current_user),
    db: Connection[Any] = Depends(get_db),
) -> Response:
    CategoryService(CategoryRepository(db)).delete_category(current_user, category_id)
    return Response(status_code=status.HTTP_204_NO_CONTENT)
