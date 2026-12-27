package org.example.novyru.Application.DTOs;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;

public record CreateRecipeRequest(
        @NotBlank @Size(max = 255) String name,
        @Size(max = 10000) String description,
        @Size(max = 40) String difficulty,
        @NotEmpty @Size(max = 100) List<@NotNull @Valid IngredientInput> ingredients,
        @NotEmpty @Size(max = 100) List<@NotBlank @Size(max = 2000) String> instructions,
        @JsonProperty("meal_type") @Size(max = 80) String mealType,
        @JsonProperty("prep_time") @PositiveOrZero Integer prepTime,
        @Positive Integer servings
) {
    public CreateRecipeRequest {
        if (prepTime == null) prepTime = 0;
        if (servings == null) servings = 1;
    }

    public CreateRecipeRequest(String name, String description, String difficulty,
                               List<IngredientInput> ingredients, List<String> instructions) {
        this(name, description, difficulty, ingredients, instructions, null, 0, 1);
    }

    public record IngredientInput(
            @NotBlank @Size(max = 255) String name,
            @Size(max = 100) String category,
            @Size(max = 50) String unit,
            @NotNull @PositiveOrZero Double quantity
    ) {}
}
