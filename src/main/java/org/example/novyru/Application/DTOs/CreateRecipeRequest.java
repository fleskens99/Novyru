package org.example.novyru.Application.DTOs;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;

public record CreateRecipeRequest(
        @NotBlank @Size(max = 255) String name,
        @Size(max = 10000) String description,
        @Size(max = 40) String difficulty,
        @NotEmpty @Size(max = 100) List<@NotNull @Valid IngredientInput> ingredients,
        @NotEmpty @Size(max = 100) List<@NotBlank @Size(max = 2000) String> instructions
) {
    public record IngredientInput(
            @NotBlank @Size(max = 255) String name,
            @Size(max = 100) String category,
            @Size(max = 50) String unit,
            @NotNull @PositiveOrZero Double quantity
    ) {}
}
