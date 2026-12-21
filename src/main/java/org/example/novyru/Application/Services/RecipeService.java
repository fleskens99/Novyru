package org.example.novyru.Application.Services;

import org.example.novyru.Application.DTOs.RecipeDto;
import org.example.novyru.Application.DTOs.RecipeResponseDto;

import org.springframework.stereotype.Service;
import org.springframework.scheduling.annotation.Async;

import java.util.List;
import java.util.concurrent.CompletableFuture;

@Service
public class RecipeService {

    private final ExternalRecipeService externalRecipeApi;

    public RecipeService(
            ExternalRecipeService externalRecipeApi
    ) {
        this.externalRecipeApi = externalRecipeApi;
    }

    // Existing method

    @Async
    public CompletableFuture<List<RecipeDto>> getRecipes() {

        List<RecipeDto> recipes =
                externalRecipeApi.getRecipes();

        return CompletableFuture.completedFuture(recipes);
    }

    // Paginated recipes

    @Async
    public CompletableFuture<RecipeResponseDto> getRecipesPage(
            int page,
            int perPage
    ) {

        RecipeResponseDto response =
                externalRecipeApi.getRecipesPage(
                        page,
                        perPage
                );

        return CompletableFuture.completedFuture(response);
    }
}