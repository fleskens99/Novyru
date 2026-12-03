package org.example.novyru.Application.Services;

import lombok.RequiredArgsConstructor;

import org.example.novyru.Domain.Interfaces.Repositories.IFavoriteRecipeRepository;

import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class FavoriteRecipeService {

    private final IFavoriteRecipeRepository favoriteRepository;
    private final ExternalRecipeService externalRecipeService;

    private final JsonMapper jsonMapper =
            JsonMapper.builder().build();

    // SAVE EXTERNAL RECIPE AS A FAVORITE
    public void addFavorite(int userId, int recipeId) {

        // Step 1: Fetch the full recipe from the external API.
        Map<String, Object> recipe =
                externalRecipeService.getRecipeById(recipeId);

        // Step 2: Convert the recipe to JSON.
        String recipeJson =
                jsonMapper.writeValueAsString(recipe);

        // Step 3: Store it in MySQL for this user.
        boolean added = favoriteRepository.addFavorite(
                userId,
                recipeId,
                recipeJson
        );

        // Step 4: Validate the addition.
        if (!added) {
            throw new RuntimeException("Failed to add favorite recipe.");
        }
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

        return favoriteRepository.isFavorite(
                userId,
                recipeId
        );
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
                .map(json ->
                        jsonMapper.readValue(json, Object.class)
                )
                .toList();
    }
}
