package org.example.novyru.Application.Controllers;

import org.example.novyru.Application.DTOs.RecipeDto;
import org.example.novyru.Application.DTOs.RecipeResponseDto;
import org.example.novyru.Application.Services.RecipeService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api")
public class RecipeController {

    private final RecipeService recipeService;

    public RecipeController(RecipeService recipeService) {
        this.recipeService = recipeService;
    }

    // Existing recipe endpoint without pagination

    @GetMapping(value = "/recipes", params = "!page")
    public CompletableFuture<List<RecipeDto>> getRecipes() {

        return recipeService.getRecipes();
    }

    // Recipe endpoint with pagination

    @GetMapping(value = "/recipes", params = "page")
    public CompletableFuture<RecipeResponseDto> getRecipesPage(

            @RequestParam("page") int page,

            @RequestParam(
                    name = "per_page",
                    defaultValue = "9"
            ) int perPage

    ) {

        if (page < 1 || perPage < 1 || perPage > 100) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid pagination parameters."
            );
        }

        return recipeService.getRecipesPage(
                page,
                perPage
        );
    }
}