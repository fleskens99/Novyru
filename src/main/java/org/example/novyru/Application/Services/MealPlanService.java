package org.example.novyru.Application.Services;

import lombok.RequiredArgsConstructor;
import org.example.novyru.Domain.Interfaces.Repositories.IMealPlanRepository;
import org.example.novyru.Domain.Models.MealPlan;
import org.example.novyru.Domain.Models.SavedWeek;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
public class MealPlanService {

    private final IMealPlanRepository plans;

    public MealPlan add(int userId, int recipeId, MealPlan.RecipeSource source,
                        LocalDate date, MealPlan.MealType type) {
        if (userId <= 0 || recipeId <= 0 || source == null || date == null || type == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid meal plan entry");
        }
        return plans.add(userId, recipeId, source, date, type)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Recipe not found"));
    }

    public CompletableFuture<List<SavedWeek>> weeks(int userId) {
        if (userId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid user ID");
        }

        return plans.findWeeks(userId)
                .exceptionally(e -> {
                    throw new ResponseStatusException(
                            HttpStatus.INTERNAL_SERVER_ERROR,
                            "Failed to retrieve meal plan", e);
                });
    }
}