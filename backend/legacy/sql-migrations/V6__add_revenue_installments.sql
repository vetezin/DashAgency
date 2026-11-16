ALTER TABLE revenues
    ADD COLUMN installment_group_id UUID,
    ADD COLUMN installment_number INTEGER NOT NULL DEFAULT 1,
    ADD COLUMN installment_count INTEGER NOT NULL DEFAULT 1,
    ADD COLUMN total_amount NUMERIC(12,2);

UPDATE revenues
SET
    installment_group_id = md5(random()::text || clock_timestamp()::text)::uuid,
    total_amount = amount
WHERE installment_group_id IS NULL OR total_amount IS NULL;

ALTER TABLE revenues
    ALTER COLUMN project_id SET NOT NULL,
    ALTER COLUMN client_id SET NOT NULL,
    ALTER COLUMN installment_group_id SET NOT NULL,
    ALTER COLUMN total_amount SET NOT NULL,
    ADD CONSTRAINT revenues_installment_number_check CHECK (installment_number >= 1),
    ADD CONSTRAINT revenues_installment_count_check CHECK (installment_count BETWEEN 1 AND 60),
    ADD CONSTRAINT revenues_installment_sequence_check CHECK (installment_number <= installment_count),
    ADD CONSTRAINT revenues_total_amount_check CHECK (total_amount > 0);

CREATE INDEX idx_revenues_project_id ON revenues(project_id);
CREATE INDEX idx_revenues_installment_group_id ON revenues(installment_group_id);
