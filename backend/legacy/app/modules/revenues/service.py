from uuid import UUID

from fastapi import HTTPException, status

from app.modules.auth.schemas import CurrentUser
from app.modules.revenues.repository import (
    RevenueCategoryNotFoundError,
    RevenueProjectNotFoundError,
    RevenueRepository,
)
from app.modules.revenues.schemas import RevenueCreate, RevenueResponse, RevenueUpdate


class RevenueService:
    def __init__(self, repository: RevenueRepository) -> None:
        self.repository = repository

    def list_revenues(
        self,
        current_user: CurrentUser,
        search: str | None,
        status_filter: str,
        project_id: int | None,
        category_id: int | None,
    ) -> list[RevenueResponse]:
        return self.repository.list(current_user.company.id, search, status_filter, project_id, category_id)

    def get_revenue(self, current_user: CurrentUser, revenue_id: int) -> RevenueResponse:
        revenue = self.repository.find_by_id(current_user.company.id, revenue_id)
        if revenue is None:
            self._not_found()
        return revenue

    def create_revenue(self, current_user: CurrentUser, payload: RevenueCreate) -> list[RevenueResponse]:
        self._require_editor(current_user)
        try:
            return self.repository.create_installments(current_user.company.id, payload)
        except RevenueProjectNotFoundError as exc:
            self._project_not_found(exc)
        except RevenueCategoryNotFoundError as exc:
            self._category_not_found(exc)

    def update_revenue(
        self,
        current_user: CurrentUser,
        revenue_id: int,
        payload: RevenueUpdate,
    ) -> RevenueResponse:
        self._require_editor(current_user)
        try:
            revenue = self.repository.update(current_user.company.id, revenue_id, payload)
        except RevenueProjectNotFoundError as exc:
            self._project_not_found(exc)
        except RevenueCategoryNotFoundError as exc:
            self._category_not_found(exc)
        if revenue is None:
            self._not_found()
        return revenue

    def update_status(
        self,
        current_user: CurrentUser,
        revenue_id: int,
        revenue_status: str,
    ) -> RevenueResponse:
        self._require_editor(current_user)
        revenue = self.repository.update_status(current_user.company.id, revenue_id, revenue_status)
        if revenue is None:
            self._not_found()
        return revenue

    def delete_group(self, current_user: CurrentUser, group_id: UUID) -> None:
        self._require_editor(current_user)
        if not self.repository.delete_group(current_user.company.id, group_id):
            self._not_found()

    @staticmethod
    def _require_editor(current_user: CurrentUser) -> None:
        if current_user.role not in {"owner", "admin"}:
            raise HTTPException(
                status_code=status.HTTP_403_FORBIDDEN,
                detail="Voce nao possui permissao para alterar receitas.",
            )

    @staticmethod
    def _not_found() -> None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Receita nao encontrada.")

    @staticmethod
    def _project_not_found(exc: Exception) -> None:
        raise HTTPException(
            status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
            detail="Projeto nao encontrado nesta empresa.",
        ) from exc

    @staticmethod
    def _category_not_found(exc: Exception) -> None:
        raise HTTPException(
            status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
            detail="Selecione uma categoria de receita ativa desta empresa.",
        ) from exc
