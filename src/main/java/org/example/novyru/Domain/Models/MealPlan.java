package org.example.novyru.Domain.Models;

import java.time.LocalDate;

public record MealPlan(int id, int userId, Recipe recipe, LocalDate mealDate,
                       MealType mealType, int servings) {
    public enum RecipeSource { API, USER }
    public enum MealType { BREAKFAST, LUNCH, DINNER, SNACK }

    public static MealPlan schedule(int userId, Recipe favorite, LocalDate date, MealType type) {
        return new MealPlan(0, userId, favorite, date, type, Math.max(1, favorite.getServings()));
    }
}
