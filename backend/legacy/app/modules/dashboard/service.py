from decimal import Decimal

from app.modules.dashboard.schemas import DashboardResponse
from app.modules.shared.schemas import CategoryMetric, ClientMetric, MonthComparison, ProjectMetric


class DashboardService:
    def build_overview(self) -> DashboardResponse:
        revenue_total = Decimal("25000")
        expense_total = Decimal("8700")
        profit_total = revenue_total - expense_total
        profit_margin = (profit_total / revenue_total * Decimal("100")).quantize(Decimal("0.01"))

        return DashboardResponse(
            month="2026-05",
            revenue_total=revenue_total,
            expense_total=expense_total,
            profit_total=profit_total,
            profit_margin=profit_margin,
            revenues_by_client=[
                ClientMetric(client_name="Cliente Alpha", revenue_total=Decimal("12000")),
                ClientMetric(client_name="Cliente Beta", revenue_total=Decimal("8000")),
                ClientMetric(client_name="Cliente Gama", revenue_total=Decimal("5000")),
            ],
            expenses_by_category=[
                CategoryMetric(category_name="Tráfego pago", expense_total=Decimal("3500")),
                CategoryMetric(category_name="Ferramentas", expense_total=Decimal("2200")),
                CategoryMetric(category_name="Freelancer", expense_total=Decimal("3000")),
            ],
            profits_by_project=[
                ProjectMetric(project_name="Campanha Inverno", profit_total=Decimal("6000")),
                ProjectMetric(project_name="Lançamento X", profit_total=Decimal("4500")),
            ],
            comparison=MonthComparison(
                current_month="2026-05",
                previous_month="2026-04",
                current_revenue=Decimal("25000"),
                previous_revenue=Decimal("21800"),
            ),
        )

