ALTER TABLE companies
    ADD COLUMN cnpj VARCHAR(14),
    ADD COLUMN email VARCHAR(255),
    ADD COLUMN phone VARCHAR(11),
    ADD COLUMN address VARCHAR(255),
    ADD COLUMN website VARCHAR(255),
    ADD COLUMN timezone VARCHAR(50) NOT NULL DEFAULT 'America/Sao_Paulo';

CREATE UNIQUE INDEX uq_companies_cnpj
    ON companies(cnpj)
    WHERE cnpj IS NOT NULL;
