-- Why: empty for accounts the shop creates.
ALTER TABLE app_user ADD COLUMN privacy_accepted_at timestamptz;
