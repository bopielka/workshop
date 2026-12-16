-- The UI used to store the brand (e.g. "Toyota") in `model` and the model name (e.g. "Corolla") in `make`.
-- Swap the values so that make = brand and model = model name.
UPDATE car SET model = make, make = model;
