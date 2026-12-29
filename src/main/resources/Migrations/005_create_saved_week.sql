CREATE TABLE saved_week (
                            user_id INT NOT NULL,
                            week_start DATE NOT NULL,
                            folder_name VARCHAR(100) NULL,
                            saved_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

                            PRIMARY KEY (user_id, week_start),

                            CONSTRAINT fk_saved_week_user
                                FOREIGN KEY (user_id)
                                    REFERENCES users(id)
                                    ON DELETE CASCADE,

                            CONSTRAINT chk_saved_week_monday
                                CHECK (WEEKDAY(week_start) = 0)

) ENGINE=InnoDB;