ALTER TABLE clients
    ADD COLUMN company_name VARCHAR(120) NOT NULL DEFAULT '',
    ADD COLUMN document VARCHAR(14) NOT NULL DEFAULT '',
    ADD COLUMN phone VARCHAR(11) NOT NULL DEFAULT '',
    ADD COLUMN address VARCHAR(255),
    ADD COLUMN notes TEXT;

CREATE UNIQUE INDEX uq_clients_company_email
    ON clients(company_id, LOWER(email))
    WHERE email IS NOT NULL;

CREATE UNIQUE INDEX uq_clients_company_document
    ON clients(company_id, document)
    WHERE document <> '';
