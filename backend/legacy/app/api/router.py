from fastapi import APIRouter

from app.modules.auth.routes import router as auth_router
from app.modules.categories.routes import router as categories_router
from app.modules.clients.routes import router as clients_router
from app.modules.companies.routes import router as companies_router
from app.modules.dashboard.routes import router as dashboard_router
from app.modules.expenses.routes import router as expenses_router
from app.modules.health.routes import router as health_router
from app.modules.projects.routes import router as projects_router
from app.modules.revenues.routes import router as revenues_router


api_router = APIRouter()
api_router.include_router(health_router)
api_router.include_router(auth_router)
api_router.include_router(companies_router)
api_router.include_router(clients_router)
api_router.include_router(projects_router)
api_router.include_router(categories_router)
api_router.include_router(revenues_router)
api_router.include_router(expenses_router)
api_router.include_router(dashboard_router)

