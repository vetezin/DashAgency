from typing import Literal

from fastapi import HTTPException, status

from app.modules.auth.schemas import CurrentUser
from app.modules.categories.repository import (
    CategoryAlreadyExistsError,
    CategoryHasDependenciesError,
    CategoryRepository,
    CategoryTypeInUseError,
)
from app.modules.categories.schemas import CategoryCreate, CategoryResponse, CategoryUpdate


class CategoryService:
    def __init__(self, repository: CategoryRepository) -> None:
        self.repository = repository

    def list_categories(
        self,
        current_user: CurrentUser,
        search: str | None,
        category_type: Literal["all", "revenue", "expense"],
        status_filter: Literal["all", "active", "inactive"],
    ) -> list[CategoryResponse]:
        return self.repository.list(current_user.company.id, search, category_type, status_filter)

    def get_category(self, current_user: CurrentUser, category_id: int) -> CategoryResponse:
        category = self.repository.find_by_id(current_user.company.id, category_id)
        if category is None:
            self._not_found()
        return category

    def create_category(self, current_user: CurrentUser, payload: CategoryCreate) -> CategoryResponse:
        self._require_editor(current_user)
        try:
            return self.repository.create(current_user.company.id, payload)
        except CategoryAlreadyExistsError as exc:
            self._already_exists(exc)

    def update_category(
        self,
        current_user: CurrentUser,
        category_id: int,
        payload: CategoryUpdate,
    ) -> CategoryResponse:
        self._require_editor(current_user)
        try:
            category = self.repository.update(current_user.company.id, category_id, payload)
        except CategoryAlreadyExistsError as exc:
            self._already_exists(exc)
        except CategoryTypeInUseError as exc:
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail="O tipo de uma categoria com lancamentos vinculados nao pode ser alterado.",
            ) from exc
        if category is None:
            self._not_found()
        return category

    def update_status(
        self,
        current_user: CurrentUser,
        category_id: int,
        is_active: bool,
    ) -> CategoryResponse:
        self._require_editor(current_user)
        category = self.repository.update_status(current_user.company.id, category_id, is_active)
        if category is None:
            self._not_found()
        return category

    def delete_category(self, current_user: CurrentUser, category_id: int) -> None:
        self._require_editor(current_user)
        try:
            deleted = self.repository.delete(current_user.company.id, category_id)
        except CategoryHasDependenciesError as exc:
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail="Esta categoria possui lancamentos vinculados. Desative-a em vez de excluir.",
            ) from exc
        if not deleted:
            self._not_found()

    @staticmethod
    def _require_editor(current_user: CurrentUser) -> None:
        if current_user.role not in {"owner", "admin"}:
            raise HTTPException(
                status_code=status.HTTP_403_FORBIDDEN,
                detail="Voce nao possui permissao para alterar categorias.",
            )

    @staticmethod
    def _not_found() -> None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Categoria nao encontrada.")

    @staticmethod
    def _already_exists(exc: Exception) -> None:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail="Ja existe uma categoria com este nome e tipo.",
        ) from exc
