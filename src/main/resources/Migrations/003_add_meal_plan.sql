CREATE TABLE meal_plan (
                           id INT NOT NULL AUTO_INCREMENT,
                           user_id INT NOT NULL,
                           recipe_id INT NOT NULL,
                           meal_date DATE NOT NULL,
                           meal_type VARCHAR(16) NOT NULL,
                           servings INT NOT NULL,

                           PRIMARY KEY (id),

                           INDEX idx_meal_user_date (user_id, meal_date),

                           CONSTRAINT fk_meal_user
                               FOREIGN KEY (user_id)
                                   REFERENCES users(id)
                                   ON DELETE CASCADE,

                           CONSTRAINT fk_meal_recipe
                               FOREIGN KEY (recipe_id)
                                   REFERENCES recipe(id)
                                   ON DELETE RESTRICT,

                           CONSTRAINT chk_meal_type
                               CHECK (meal_type IN (
                                                    'BREAKFAST',
                                                    'LUNCH',
                                                    'DINNER',
                                                    'SNACK'
                                   )),

                           CONSTRAINT chk_meal_servings
                               CHECK (servings > 0)

) ENGINE=InnoDB;

ALTER TABLE recipe
    ADD COLUMN servings INT NULL,
    ADD CONSTRAINT chk_recipe_servings
        CHECK (servings > 0);