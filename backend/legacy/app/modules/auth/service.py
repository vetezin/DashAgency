from datetime import UTC, datetime

from fastapi import HTTPException, status

from app.core.security import create_access_token, hash_password, verify_password
from app.modules.auth.repository import AuthRepository
from app.modules.auth.schemas import (
    CompanyContext,
    CurrentUser,
    LoginResponse,
    RegisterCompanyRequest,
    RegisterCompanyResponse,
    SubscriptionContext,
    UserAuthContextRecord,
)


class AuthService:
    def __init__(self, repository: AuthRepository) -> None:
        self.repository = repository

    def login(self, identifier: str, password: str) -> LoginResponse:
        user = self.repository.find_user_by_identifier(identifier)

        if user is None or not user.is_active:
            raise HTTPException(
                status_code=status.HTTP_401_UNAUTHORIZED,
                detail="Usuario, e-mail ou senha invalidos.",
            )

        if not verify_password(password, user.password_hash):
            raise HTTPException(
                status_code=status.HTTP_401_UNAUTHORIZED,
                detail="Usuario, e-mail ou senha invalidos.",
            )

        token = create_access_token(
            subject=user.email,
            user_id=user.id,
            company_id=user.company_id,
        )

        return LoginResponse(
            access_token=token,
            user=self._build_current_user(user),
        )

    def register_company(self, payload: RegisterCompanyRequest) -> RegisterCompanyResponse:
        existing_user = self.repository.find_user_by_identifier(str(payload.email))
        if existing_user is not None:
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail="Ja existe um usuario cadastrado com este e-mail.",
            )

        existing_username = self.repository.find_user_by_identifier(payload.username)
        if existing_username is not None:
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail="Este nome de usuario ja esta em uso.",
            )

        password_hash = hash_password(payload.password)
        company_id, user_id, subscription_id = self.repository.create_company_owner_with_pending_subscription(
            payload,
            password_hash,
        )

        return RegisterCompanyResponse(
            company_id=company_id,
            user_id=user_id,
            subscription_id=subscription_id,
            status="pending",
            message="Conta criada com sucesso. Aguarde a ativacao manual da assinatura.",
        )

    def build_current_user_from_id(self, user_id: int) -> CurrentUser:
        user = self.repository.find_active_user_by_id(user_id)
        if user is None:
            raise HTTPException(
                status_code=status.HTTP_401_UNAUTHORIZED,
                detail="Usuario nao encontrado ou inativo.",
            )
        return self._build_current_user(user)

    def _build_current_user(self, user: UserAuthContextRecord) -> CurrentUser:
        return CurrentUser(
            id=user.id,
            name=user.name,
            username=user.username,
            email=user.email,
            is_active=user.is_active,
            role=user.role,
            company=CompanyContext(
                id=user.company_id,
                name=user.company_name,
                status=user.company_status,
            ),
            subscription=self._build_subscription_context(user),
        )

    def _build_subscription_context(self, user: UserAuthContextRecord) -> SubscriptionContext | None:
        if user.subscription_id is None or user.plan_id is None or user.plan_code is None or user.plan_name is None:
            return None

        access_active = self._is_access_active(
            company_status=user.company_status,
            subscription_status=user.subscription_status,
            expires_at=user.subscription_expires_at,
        )

        return SubscriptionContext(
            id=user.subscription_id,
            status=user.subscription_status or "pending",
            plan_id=user.plan_id,
            plan_code=user.plan_code,
            plan_name=user.plan_name,
            expires_at=user.subscription_expires_at,
            access_active=access_active,
        )

    def _is_access_active(
        self,
        company_status: str,
        subscription_status: str | None,
        expires_at: datetime | None,
    ) -> bool:
        if company_status != "active":
            return False

        if subscription_status != "active":
            return False

        if expires_at is None:
            return True

        return expires_at >= datetime.now(UTC)
