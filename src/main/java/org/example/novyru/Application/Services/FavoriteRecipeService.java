package org.example.novyru.Application.Services;

import lombok.RequiredArgsConstructor;
import org.example.novyru.Domain.Interfaces.Repositories.IFavoriteRecipeRepository;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
public class FavoriteRecipeService {

    private final IFavoriteRecipeRepository favoriteRepository;
    private final ExternalRecipeService externalRecipeService;
    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @Async
    public CompletableFuture<Void> addFavorite(int userId, int recipeId) {
        Map<String, Object> recipe = externalRecipeService.getRecipeById(recipeId);
        String recipeJson = jsonMapper.writeValueAsString(recipe);

        if (!favoriteRepository.addFavorite(userId, recipeId, recipeJson)) {
            throw new IllegalStateException("Failed to add favorite recipe.");
        }

        return CompletableFuture.completedFuture(null);
    }

    public void removeFavorite(int userId, int recipeId) {
        if (!favoriteRepository.removeFavorite(userId, recipeId)) {
            throw new IllegalStateException("Failed to remove favorite recipe.");
        }
    }

    public boolean isFavorite(int userId, int recipeId) {
        return favoriteRepository.isFavorite(userId, recipeId);
    }

    public List<Integer> getFavoriteRecipeIds(int userId) {
        return favoriteRepository.findFavoriteRecipeIdsByUserId(userId);
    }

    public List<Object> getFavoriteRecipes(int userId) {
        return favoriteRepository.findFavoriteRecipeJsonByUserId(userId)
                .stream()
                .map(json -> jsonMapper.readValue(json, Object.class))
                .toList();
    }
}
