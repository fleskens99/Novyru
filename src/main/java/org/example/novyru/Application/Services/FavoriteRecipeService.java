package org.example.novyru.Application.Services;

import lombok.RequiredArgsConstructor;

import org.example.novyru.Domain.Interfaces.Repositories.IFavoriteRecipeRepository;

import org.springframework.stereotype.Service;
import org.springframework.scheduling.annotation.Async;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
public class FavoriteRecipeService {

    private final IFavoriteRecipeRepository favoriteRepository;
    private final ExternalRecipeService externalRecipeService;

    private final JsonMapper jsonMapper =
            JsonMapper.builder().build();

    // SAVE EXTERNAL RECIPE AS A FAVORITE
    @Async
    public CompletableFuture<Void> addFavorite(int userId, int recipeId) {

        Map<String, Object> recipe =
                externalRecipeService.getRecipeById(recipeId);

        String recipeJson =
                jsonMapper.writeValueAsString(recipe);

        boolean added = favoriteRepository.addFavorite(
                userId,
                recipeId,
                recipeJson
        );

        if (!added) {
            throw new RuntimeException("Failed to add favorite recipe.");
        }

        return CompletableFuture.completedFuture(null);
    }

    // REMOVE FAVORITE
    public void removeFavorite(int userId, int recipeId) {

        boolean removed = favoriteRepository.removeFavorite(
                userId,
                recipeId
        );

        if (!removed) {
            throw new RuntimeException("Failed to remove favorite recipe.");
        }
    }

    // CHECK FAVORITE
    public boolean isFavorite(int userId, int recipeId) {

        return favoriteRepository.isFavorite(userId, recipeId);
    }

    // GET ONLY FAVORITE IDS
    public List<Integer> getFavoriteRecipeIds(int userId) {

        return favoriteRepository
                .findFavoriteRecipeIdsByUserId(userId);
    }

    // GET FULL SAVED RECIPE OBJECTS
    public List<Object> getFavoriteRecipes(int userId) {

        return favoriteRepository
                .findFavoriteRecipeJsonByUserId(userId)
                .stream()
                .map(json -> jsonMapper.readValue(json, Object.class))
                .toList();
    }
}