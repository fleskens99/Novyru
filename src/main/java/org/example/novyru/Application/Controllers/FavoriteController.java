package org.example.novyru.Application.Controllers;

import lombok.RequiredArgsConstructor;
import org.example.novyru.Application.DTOs.AddFavoriteRequestDto;
import org.example.novyru.Application.DTOs.FavoriteStatusResponseDto;
import org.example.novyru.Application.Services.FavoriteRecipeService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/users/{userId}/favorites")
@RequiredArgsConstructor
public class FavoriteController {

    private final FavoriteRecipeService favoriteRecipeService;

    @PostMapping
    public CompletableFuture<ResponseEntity<Void>> addFavorite(
            @PathVariable int userId,
            @RequestBody AddFavoriteRequestDto dto) {

        URI location = URI.create("/api/users/" + userId + "/favorites/" + dto.recipeId());

        return favoriteRecipeService.addFavorite(userId, dto.recipeId())
                .thenApply(ignored -> ResponseEntity.created(location).build());
    }

    @DeleteMapping("/{recipeId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeFavorite(@PathVariable int userId, @PathVariable int recipeId) {
        favoriteRecipeService.removeFavorite(userId, recipeId);
    }

    @GetMapping
    public List<Integer> getFavoriteRecipeIds(@PathVariable int userId) {
        return favoriteRecipeService.getFavoriteRecipeIds(userId);
    }

    @GetMapping("/recipes")
    public Callable<List<Object>> getFavoriteRecipes(@PathVariable int userId) {
        return () -> favoriteRecipeService.getFavoriteRecipes(userId);
    }

    @GetMapping("/{recipeId}/status")
    public FavoriteStatusResponseDto isFavorite(
            @PathVariable int userId, @PathVariable int recipeId) {

        boolean favorite = favoriteRecipeService.isFavorite(userId, recipeId);
        return new FavoriteStatusResponseDto(favorite);
    }
}
