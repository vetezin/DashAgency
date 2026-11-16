from uuid import UUID

from fastapi import HTTPException, status

from app.modules.auth.schemas import CurrentUser
from app.modules.expenses.repository import (
    ExpenseCategoryNotFoundError,
    ExpenseProjectNotFoundError,
    ExpenseRepository,
)
from app.modules.expenses.schemas import ExpenseCreate, ExpenseResponse, ExpenseUpdate


class ExpenseService:
    def __init__(self, repository: ExpenseRepository) -> None:
        self.repository = repository

    def list_expenses(
        self,
        current_user: CurrentUser,
        search: str | None,
        status_filter: str,
        project_id: int | None,
        category_id: int | None,
    ) -> list[ExpenseResponse]:
        return self.repository.list(current_user.company.id, search, status_filter, project_id, category_id)

    def get_expense(self, current_user: CurrentUser, expense_id: int) -> ExpenseResponse:
        expense = self.repository.find_by_id(current_user.company.id, expense_id)
        if expense is None:
            self._not_found()
        return expense

    def create_expense(self, current_user: CurrentUser, payload: ExpenseCreate) -> list[ExpenseResponse]:
        self._require_editor(current_user)
        try:
            return self.repository.create_installments(current_user.company.id, payload)
        except ExpenseProjectNotFoundError as exc:
            self._project_not_found(exc)
        except ExpenseCategoryNotFoundError as exc:
            self._category_not_found(exc)

    def update_expense(
        self,
        current_user: CurrentUser,
        expense_id: int,
        payload: ExpenseUpdate,
    ) -> ExpenseResponse:
        self._require_editor(current_user)
        try:
            expense = self.repository.update(current_user.company.id, expense_id, payload)
        except ExpenseProjectNotFoundError as exc:
            self._project_not_found(exc)
        except ExpenseCategoryNotFoundError as exc:
            self._category_not_found(exc)
        if expense is None:
            self._not_found()
        return expense

    def update_status(
        self,
        current_user: CurrentUser,
        expense_id: int,
        expense_status: str,
    ) -> ExpenseResponse:
        self._require_editor(current_user)
        expense = self.repository.update_status(current_user.company.id, expense_id, expense_status)
        if expense is None:
            self._not_found()
        return expense

    def delete_group(self, current_user: CurrentUser, group_id: UUID) -> None:
        self._require_editor(current_user)
        if not self.repository.delete_group(current_user.company.id, group_id):
            self._not_found()

    @staticmethod
    def _require_editor(current_user: CurrentUser) -> None:
        if current_user.role not in {"owner", "admin"}:
            raise HTTPException(
                status_code=status.HTTP_403_FORBIDDEN,
                detail="Voce nao possui permissao para alterar despesas.",
            )

    @staticmethod
    def _not_found() -> None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Despesa nao encontrada.")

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
            detail="Selecione uma categoria de despesa ativa desta empresa.",
        ) from exc
