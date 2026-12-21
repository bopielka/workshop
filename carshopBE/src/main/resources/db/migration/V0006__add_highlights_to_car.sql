-- Short facts worth pointing out in a listing, e.g. "heated seats", in the order they are shown.
ALTER TABLE car ADD COLUMN highlights TEXT[] NOT NULL DEFAULT '{}';
