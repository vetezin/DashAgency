from fastapi import APIRouter

from app.modules.dashboard.schemas import DashboardResponse
from app.modules.dashboard.service import DashboardService


router = APIRouter(prefix="/dashboard", tags=["dashboard"])
service = DashboardService()


@router.get("/overview", response_model=DashboardResponse)
def get_dashboard_overview() -> DashboardResponse:
    return service.build_overview()

