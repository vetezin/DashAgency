from typing import Any, Literal

from fastapi import APIRouter, Depends, Query, Response, status
from psycopg import Connection

from app.core.deps import get_current_user
from app.db.connection import get_db
from app.modules.auth.schemas import CurrentUser
from app.modules.clients.repository import ClientRepository
from app.modules.clients.schemas import (
    ClientCreate,
    ClientResponse,
    ClientStatusUpdate,
    ClientUpdate,
)
from app.modules.clients.service import ClientService


router = APIRouter(prefix="/clients", tags=["clients"])


@router.get("", response_model=list[ClientResponse])
def list_clients(
    search: str | None = Query(default=None, max_length=120),
    status_filter: Literal["all", "active", "inactive"] = Query(default="all", alias="status"),
    current_user: CurrentUser = Depends(get_current_user),
    db: Connection[Any] = Depends(get_db),
) -> list[ClientResponse]:
    return ClientService(ClientRepository(db)).list_clients(current_user, search, status_filter)


@router.post("", response_model=ClientResponse, status_code=status.HTTP_201_CREATED)
def create_client(
    payload: ClientCreate,
    current_user: CurrentUser = Depends(get_current_user),
    db: Connection[Any] = Depends(get_db),
) -> ClientResponse:
    return ClientService(ClientRepository(db)).create_client(current_user, payload)


@router.get("/{client_id}", response_model=ClientResponse)
def get_client(
    client_id: int,
    current_user: CurrentUser = Depends(get_current_user),
    db: Connection[Any] = Depends(get_db),
) -> ClientResponse:
    return ClientService(ClientRepository(db)).get_client(current_user, client_id)


@router.put("/{client_id}", response_model=ClientResponse)
def update_client(
    client_id: int,
    payload: ClientUpdate,
    current_user: CurrentUser = Depends(get_current_user),
    db: Connection[Any] = Depends(get_db),
) -> ClientResponse:
    return ClientService(ClientRepository(db)).update_client(current_user, client_id, payload)


@router.patch("/{client_id}/status", response_model=ClientResponse)
def update_client_status(
    client_id: int,
    payload: ClientStatusUpdate,
    current_user: CurrentUser = Depends(get_current_user),
    db: Connection[Any] = Depends(get_db),
) -> ClientResponse:
    return ClientService(ClientRepository(db)).update_status(current_user, client_id, payload.is_active)


@router.delete("/{client_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_client(
    client_id: int,
    current_user: CurrentUser = Depends(get_current_user),
    db: Connection[Any] = Depends(get_db),
) -> Response:
    ClientService(ClientRepository(db)).delete_client(current_user, client_id)
    return Response(status_code=status.HTTP_204_NO_CONTENT)
