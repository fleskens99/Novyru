package org.example.novyru.Domain.Interfaces.Repositories;

import org.example.novyru.Domain.Models.MealPlan;
import org.example.novyru.Domain.Models.SavedWeek;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public interface IMealPlanRepository {

    Optional<MealPlan> add(int userId, int recipeId, MealPlan.RecipeSource source,
                           LocalDate date, MealPlan.MealType type);

    CompletableFuture<List<SavedWeek>> findWeeks(int userId);
}