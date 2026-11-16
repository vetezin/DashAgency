from fastapi import HTTPException, status

from app.modules.auth.schemas import CurrentUser
from app.modules.companies.repository import CompanyCnpjAlreadyExistsError, CompanyRepository
from app.modules.companies.schemas import CompanyResponse, CompanyUpdate


class CompanyService:
    def __init__(self, repository: CompanyRepository) -> None:
        self.repository = repository

    def get_current_company(self, current_user: CurrentUser) -> CompanyResponse:
        company = self.repository.find_by_id(current_user.company.id)
        if company is None:
            raise HTTPException(
                status_code=status.HTTP_404_NOT_FOUND,
                detail="Empresa nao encontrada.",
            )
        return company

    def update_current_company(
        self,
        current_user: CurrentUser,
        payload: CompanyUpdate,
    ) -> CompanyResponse:
        if current_user.role not in {"owner", "admin"}:
            raise HTTPException(
                status_code=status.HTTP_403_FORBIDDEN,
                detail="Voce nao possui permissao para alterar os dados da empresa.",
            )

        try:
            return self.repository.update(current_user.company.id, payload)
        except CompanyCnpjAlreadyExistsError as exc:
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail="Este CNPJ ja esta cadastrado em outra empresa.",
            ) from exc

    def deactivate_current_company(self, current_user: CurrentUser) -> None:
        if current_user.role != "owner":
            raise HTTPException(
                status_code=status.HTTP_403_FORBIDDEN,
                detail="Somente o proprietario pode desativar a empresa.",
            )

        if not self.repository.deactivate(current_user.company.id):
            raise HTTPException(
                status_code=status.HTTP_404_NOT_FOUND,
                detail="Empresa nao encontrada ou ja desativada.",
            )
