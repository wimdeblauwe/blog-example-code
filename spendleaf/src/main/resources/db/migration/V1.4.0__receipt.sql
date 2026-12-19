-- The receipts of an expense: what the application shows and checks about each file.
-- The content of the files lives behind ReceiptStorage, in receipt_content below for now.
CREATE TABLE receipt
(
    id           UUID PRIMARY KEY,
    expense_id   UUID                     NOT NULL REFERENCES expense (id),
    file_name    VARCHAR                  NOT NULL,
    content_type VARCHAR                  NOT NULL,
    size         BIGINT                   NOT NULL,
    uploaded_at  TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX receipt_expense_id_idx ON receipt (expense_id);

-- The content of the receipts, for the database implementation of ReceiptStorage.
-- A separate table, so listing the receipts never reads the files.
-- No foreign key to receipt: the content is stored in a transaction of its own, before the receipt is saved,
-- just like it would be with a storage outside the database.
CREATE TABLE receipt_content
(
    receipt_id UUID PRIMARY KEY,
    content    BYTEA NOT NULL
);
