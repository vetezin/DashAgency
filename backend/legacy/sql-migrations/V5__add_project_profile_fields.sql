ALTER TABLE projects
    ADD COLUMN description TEXT;

ALTER TABLE projects
    ADD CONSTRAINT projects_expected_revenue_check CHECK (expected_revenue >= 0),
    ADD CONSTRAINT projects_expected_cost_check CHECK (expected_cost >= 0),
    ADD CONSTRAINT projects_status_check
        CHECK (status IN ('planned', 'active', 'paused', 'completed', 'cancelled'));

CREATE UNIQUE INDEX uq_projects_company_name
    ON projects(company_id, LOWER(name));
