-- Promoted listings are the "recommended" ones on the homepage.
ALTER TABLE car ADD COLUMN is_promoted BOOLEAN NOT NULL DEFAULT FALSE;
