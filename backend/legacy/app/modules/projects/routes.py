from typing import Any, Literal

from fastapi import APIRouter, Depends, Query, Response, status
from psycopg import Connection

from app.core.deps import get_current_user
from app.db.connection import get_db
from app.modules.auth.schemas import CurrentUser
from app.modules.projects.repository import ProjectRepository
from app.modules.projects.schemas import (
    ProjectCreate,
    ProjectResponse,
    ProjectStatus,
    ProjectStatusUpdate,
    ProjectUpdate,
)
from app.modules.projects.service import ProjectService


router = APIRouter(prefix="/projects", tags=["projects"])


@router.get("", response_model=list[ProjectResponse])
def list_projects(
    search: str | None = Query(default=None, max_length=120),
    status_filter: Literal["all", "planned", "active", "paused", "completed", "cancelled"] = Query(
        default="all",
        alias="status",
    ),
    current_user: CurrentUser = Depends(get_current_user),
    db: Connection[Any] = Depends(get_db),
) -> list[ProjectResponse]:
    return ProjectService(ProjectRepository(db)).list_projects(current_user, search, status_filter)


@router.post("", response_model=ProjectResponse, status_code=status.HTTP_201_CREATED)
def create_project(
    payload: ProjectCreate,
    current_user: CurrentUser = Depends(get_current_user),
    db: Connection[Any] = Depends(get_db),
) -> ProjectResponse:
    return ProjectService(ProjectRepository(db)).create_project(current_user, payload)


@router.get("/{project_id}", response_model=ProjectResponse)
def get_project(
    project_id: int,
    current_user: CurrentUser = Depends(get_current_user),
    db: Connection[Any] = Depends(get_db),
) -> ProjectResponse:
    return ProjectService(ProjectRepository(db)).get_project(current_user, project_id)


@router.put("/{project_id}", response_model=ProjectResponse)
def update_project(
    project_id: int,
    payload: ProjectUpdate,
    current_user: CurrentUser = Depends(get_current_user),
    db: Connection[Any] = Depends(get_db),
) -> ProjectResponse:
    return ProjectService(ProjectRepository(db)).update_project(current_user, project_id, payload)


@router.patch("/{project_id}/status", response_model=ProjectResponse)
def update_project_status(
    project_id: int,
    payload: ProjectStatusUpdate,
    current_user: CurrentUser = Depends(get_current_user),
    db: Connection[Any] = Depends(get_db),
) -> ProjectResponse:
    return ProjectService(ProjectRepository(db)).update_status(current_user, project_id, payload.status)


@router.delete("/{project_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_project(
    project_id: int,
    current_user: CurrentUser = Depends(get_current_user),
    db: Connection[Any] = Depends(get_db),
) -> Response:
    ProjectService(ProjectRepository(db)).delete_project(current_user, project_id)
    return Response(status_code=status.HTTP_204_NO_CONTENT)
