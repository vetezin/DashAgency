from app.modules.shared.schemas import (
    CategoryMetric,
    ClientMetric,
    FinancialSummary,
    MonthComparison,
    ProjectMetric,
)


class DashboardResponse(FinancialSummary):
    revenues_by_client: list[ClientMetric]
    expenses_by_category: list[CategoryMetric]
    profits_by_project: list[ProjectMetric]
    comparison: MonthComparison

