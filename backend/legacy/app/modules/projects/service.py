from fastapi import HTTPException, status

from app.modules.auth.schemas import CurrentUser
from app.modules.projects.repository import (
    ProjectAlreadyExistsError,
    ProjectClientNotFoundError,
    ProjectHasDependenciesError,
    ProjectRepository,
)
from app.modules.projects.schemas import ProjectCreate, ProjectResponse, ProjectUpdate


class ProjectService:
    def __init__(self, repository: ProjectRepository) -> None:
        self.repository = repository

    def list_projects(
        self,
        current_user: CurrentUser,
        search: str | None,
        status_filter: str,
    ) -> list[ProjectResponse]:
        return self.repository.list(current_user.company.id, search, status_filter)

    def get_project(self, current_user: CurrentUser, project_id: int) -> ProjectResponse:
        project = self.repository.find_by_id(current_user.company.id, project_id)
        if project is None:
            self._not_found()
        return project

    def create_project(self, current_user: CurrentUser, payload: ProjectCreate) -> ProjectResponse:
        self._require_editor(current_user)
        try:
            return self.repository.create(current_user.company.id, payload)
        except ProjectAlreadyExistsError as exc:
            self._already_exists(exc)
        except ProjectClientNotFoundError as exc:
            self._client_not_found(exc)

    def update_project(
        self,
        current_user: CurrentUser,
        project_id: int,
        payload: ProjectUpdate,
    ) -> ProjectResponse:
        self._require_editor(current_user)
        try:
            project = self.repository.update(current_user.company.id, project_id, payload)
        except ProjectAlreadyExistsError as exc:
            self._already_exists(exc)
        except ProjectClientNotFoundError as exc:
            self._client_not_found(exc)
        if project is None:
            self._not_found()
        return project

    def update_status(
        self,
        current_user: CurrentUser,
        project_id: int,
        project_status: str,
    ) -> ProjectResponse:
        self._require_editor(current_user)
        project = self.repository.update_status(current_user.company.id, project_id, project_status)
        if project is None:
            self._not_found()
        return project

    def delete_project(self, current_user: CurrentUser, project_id: int) -> None:
        self._require_editor(current_user)
        try:
            deleted = self.repository.delete(current_user.company.id, project_id)
        except ProjectHasDependenciesError as exc:
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail="Este projeto possui lancamentos vinculados e nao pode ser excluido.",
            ) from exc
        if not deleted:
            self._not_found()

    @staticmethod
    def _require_editor(current_user: CurrentUser) -> None:
        if current_user.role not in {"owner", "admin"}:
            raise HTTPException(
                status_code=status.HTTP_403_FORBIDDEN,
                detail="Voce nao possui permissao para alterar projetos.",
            )

    @staticmethod
    def _not_found() -> None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Projeto nao encontrado.")

    @staticmethod
    def _already_exists(exc: Exception) -> None:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail="Ja existe um projeto com este nome nesta empresa.",
        ) from exc

    @staticmethod
    def _client_not_found(exc: Exception) -> None:
        raise HTTPException(
            status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
            detail="Cliente nao encontrado nesta empresa.",
        ) from exc
