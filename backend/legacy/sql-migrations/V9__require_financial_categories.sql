INSERT INTO categories (company_id, name, type, is_active)
SELECT DISTINCT r.company_id, 'Servicos', 'revenue', TRUE
FROM revenues r
WHERE r.category_id IS NULL
  AND NOT EXISTS (
      SELECT 1 FROM categories c
      WHERE c.company_id = r.company_id
        AND c.type = 'revenue'
        AND LOWER(c.name) = LOWER('Servicos')
  );

INSERT INTO categories (company_id, name, type, is_active)
SELECT DISTINCT e.company_id, 'Software e ferramentas', 'expense', TRUE
FROM expenses e
WHERE e.category_id IS NULL
  AND NOT EXISTS (
      SELECT 1 FROM categories c
      WHERE c.company_id = e.company_id
        AND c.type = 'expense'
        AND LOWER(c.name) = LOWER('Software e ferramentas')
  );

UPDATE revenues r
SET category_id = c.id
FROM categories c
WHERE r.category_id IS NULL
  AND c.company_id = r.company_id
  AND c.type = 'revenue'
  AND LOWER(c.name) = LOWER('Servicos');

UPDATE expenses e
SET category_id = c.id
FROM categories c
WHERE e.category_id IS NULL
  AND c.company_id = e.company_id
  AND c.type = 'expense'
  AND LOWER(c.name) = LOWER('Software e ferramentas');

ALTER TABLE revenues ALTER COLUMN category_id SET NOT NULL;
ALTER TABLE expenses ALTER COLUMN category_id SET NOT NULL;

CREATE UNIQUE INDEX uq_categories_company_type_name
    ON categories(company_id, type, LOWER(name));
CREATE INDEX idx_revenues_category_id ON revenues(category_id);
CREATE INDEX idx_expenses_category_id ON expenses(category_id);
