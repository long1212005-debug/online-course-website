ALTER TABLE transaction_history ADD CONSTRAINT uq_transaction_reference UNIQUE (transaction_id);
