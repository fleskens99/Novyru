package org.example.novyru.Application.Controllers;

import jakarta.validation.Valid;
import org.example.novyru.Application.DTOs.CreateRecipeRequest;
import org.example.novyru.Application.Services.PersonalRecipeService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/recipes")
public class PersonalRecipeController {

    private final PersonalRecipeService service;

    public PersonalRecipeController(PersonalRecipeService service) {
        this.service = service;
    }

    public record CreatedRecipe(int id) {}

    @PutMapping(value = "/{recipeId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(
            @SessionAttribute(name = "authenticatedUserId", required = false) Integer userId,
            @PathVariable("recipeId") int recipeId,
            @Valid @RequestBody CreateRecipeRequest request) {
        service.update(userId, recipeId, request);
    }

    @DeleteMapping("/{recipeId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @SessionAttribute(name = "authenticatedUserId", required = false) Integer userId,
            @PathVariable("recipeId") int recipeId) {
        service.delete(userId, recipeId);
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public CreatedRecipe create(
            @SessionAttribute(name = "authenticatedUserId", required = false) Integer userId,
            @Valid @RequestBody CreateRecipeRequest request) {
        return new CreatedRecipe(service.create(userId, request));
    }
}
