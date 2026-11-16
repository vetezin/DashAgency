from typing import Literal

from fastapi import HTTPException, status

from app.modules.auth.schemas import CurrentUser
from app.modules.clients.repository import (
    ClientAlreadyExistsError,
    ClientHasDependenciesError,
    ClientRepository,
)
from app.modules.clients.schemas import ClientCreate, ClientResponse, ClientUpdate


class ClientService:
    def __init__(self, repository: ClientRepository) -> None:
        self.repository = repository

    def list_clients(
        self,
        current_user: CurrentUser,
        search: str | None,
        status_filter: Literal["all", "active", "inactive"],
    ) -> list[ClientResponse]:
        return self.repository.list(current_user.company.id, search, status_filter)

    def get_client(self, current_user: CurrentUser, client_id: int) -> ClientResponse:
        client = self.repository.find_by_id(current_user.company.id, client_id)
        if client is None:
            self._not_found()
        return client

    def create_client(self, current_user: CurrentUser, payload: ClientCreate) -> ClientResponse:
        self._require_editor(current_user)
        try:
            return self.repository.create(current_user.company.id, payload)
        except ClientAlreadyExistsError as exc:
            self._already_exists(exc)

    def update_client(
        self,
        current_user: CurrentUser,
        client_id: int,
        payload: ClientUpdate,
    ) -> ClientResponse:
        self._require_editor(current_user)
        try:
            client = self.repository.update(current_user.company.id, client_id, payload)
        except ClientAlreadyExistsError as exc:
            self._already_exists(exc)
        if client is None:
            self._not_found()
        return client

    def update_status(
        self,
        current_user: CurrentUser,
        client_id: int,
        is_active: bool,
    ) -> ClientResponse:
        self._require_editor(current_user)
        client = self.repository.update_status(current_user.company.id, client_id, is_active)
        if client is None:
            self._not_found()
        return client

    def delete_client(self, current_user: CurrentUser, client_id: int) -> None:
        self._require_editor(current_user)
        try:
            deleted = self.repository.delete(current_user.company.id, client_id)
        except ClientHasDependenciesError as exc:
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail="Este cliente possui projetos ou lancamentos vinculados. Desative-o em vez de excluir.",
            ) from exc
        if not deleted:
            self._not_found()

    @staticmethod
    def _require_editor(current_user: CurrentUser) -> None:
        if current_user.role not in {"owner", "admin"}:
            raise HTTPException(
                status_code=status.HTTP_403_FORBIDDEN,
                detail="Voce nao possui permissao para alterar clientes.",
            )

    @staticmethod
    def _not_found() -> None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Cliente nao encontrado.")

    @staticmethod
    def _already_exists(exc: Exception) -> None:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail="Ja existe um cliente com este e-mail ou CPF/CNPJ nesta empresa.",
        ) from exc
