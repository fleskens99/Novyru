package org.example.novyru.Application.Controllers;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.example.novyru.Application.DTOs.RecipeDto;
import org.example.novyru.Application.DTOs.RecipeResponseDto;
import org.example.novyru.Application.Services.RecipeService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/recipes")
@RequiredArgsConstructor
public class RecipeController {

    private final RecipeService recipeService;

    @GetMapping(params = "!page")
    public CompletableFuture<List<RecipeDto>> getRecipes() {
        return recipeService.getRecipes();
    }

    @GetMapping(params = "page")
    public CompletableFuture<RecipeResponseDto> getRecipesPage(
            @RequestParam("page") @Min(1) int page,
            @RequestParam(name = "per_page", defaultValue = "9") @Min(1) @Max(100) int perPage) {

        return recipeService.getRecipesPage(page, perPage);
    }
}
