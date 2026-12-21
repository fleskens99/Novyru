USE novyru;

ALTER TABLE recipe
    ADD COLUMN meal_type VARCHAR(80) NULL,
    ADD COLUMN image_url TEXT NULL,
    ADD COLUMN servings INT NOT NULL DEFAULT 1,
    ADD COLUMN prep_time INT NOT NULL DEFAULT 0,
    ADD COLUMN cook_time INT NOT NULL DEFAULT 0,
    ADD CONSTRAINT chk_recipe_servings
        CHECK (servings > 0),
    ADD CONSTRAINT chk_recipe_prep_time
        CHECK (prep_time >= 0),
    ADD CONSTRAINT chk_recipe_cook_time
        CHECK (cook_time >= 0);