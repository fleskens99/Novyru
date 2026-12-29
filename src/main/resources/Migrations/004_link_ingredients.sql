ALTER TABLE ingredient
    ADD COLUMN recipe_id INT NULL,
    ADD CONSTRAINT fk_ingredient_recipe
        FOREIGN KEY (recipe_id)
        REFERENCES recipe(id)
        ON DELETE RESTRICT;