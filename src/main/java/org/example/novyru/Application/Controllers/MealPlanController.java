package org.example.novyru.Application.Controllers;

import lombok.RequiredArgsConstructor;
import org.example.novyru.Application.DTOs.MealPlanDto;
import org.example.novyru.Application.Mappers.MealPlanDtoMapper;
import org.example.novyru.Application.Services.MealPlanService;
import org.example.novyru.Domain.Models.MealPlan;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/users/{userId}/meal-plan")
public class MealPlanController {

    private final MealPlanService service;
    private final MealPlanDtoMapper mapper;

    @ModelAttribute
    public void checkOwner(
            @PathVariable int userId,
            @SessionAttribute(name = "authenticatedUserId", required = false)
            Integer sessionId) {

        if (sessionId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Authentication required");
        }

        if (sessionId != userId) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Access denied");
        }
    }

    public record AddRecipe(int recipeId, MealPlan.RecipeSource source,
                            LocalDate mealDate, MealPlan.MealType mealType) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MealPlanDto.Entry add(@PathVariable int userId, @RequestBody AddRecipe request) {
        return mapper.toEntry(service.add(userId, request.recipeId(), request.source(),
                request.mealDate(), request.mealType()));
    }

    @GetMapping
    public CompletableFuture<List<MealPlanDto>> weeks(@PathVariable int userId) {
        return service.weeks(userId)
                .thenApply(mapper::toDtos);
    }
}