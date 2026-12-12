-- Every expense now belongs to the user who created it.
-- The expenses from before there were users go to one of the demo users.
ALTER TABLE expense ADD COLUMN owner VARCHAR;

UPDATE expense
SET owner = 'alice';

ALTER TABLE expense ALTER COLUMN owner SET NOT NULL;

CREATE INDEX expense_owner_idx ON expense (owner);
