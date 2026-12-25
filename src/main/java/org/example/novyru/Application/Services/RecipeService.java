package org.example.novyru.Application.Services;

import lombok.RequiredArgsConstructor;
import org.example.novyru.Application.DTOs.RecipeDto;
import org.example.novyru.Application.DTOs.RecipeResponseDto;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
public class RecipeService {

    private final ExternalRecipeService externalRecipeApi;

    @Async
    public CompletableFuture<List<RecipeDto>> getRecipes() {
        return CompletableFuture.completedFuture(externalRecipeApi.getRecipes());
    }

    @Async
    public CompletableFuture<RecipeResponseDto> getRecipesPage(int page, int perPage) {
        if (page < 1 || perPage < 1 || perPage > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid pagination parameters.");
        }

        return CompletableFuture.completedFuture(externalRecipeApi.getRecipesPage(page, perPage));
    }
}
