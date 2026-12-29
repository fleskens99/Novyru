package org.example.novyru.Domain.Models;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record SavedWeek(int userId, LocalDate weekStart, String folderName,
                        Instant savedAt, List<MealPlan> meals) {
    public SavedWeek {
        meals = List.copyOf(meals);
    }

    public static SavedWeek create(int userId, LocalDate start, String name) {
        return new SavedWeek(userId, start, name.strip(), null, List.of());
    }
}
