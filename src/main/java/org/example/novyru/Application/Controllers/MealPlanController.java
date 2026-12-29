package org.example.novyru.Application.Controllers;

import lombok.RequiredArgsConstructor;
import org.example.novyru.Application.DTOs.MealPlanDto;
import org.example.novyru.Application.Mappers.MealPlanDtoMapper;
import org.example.novyru.Application.Services.MealPlanService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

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

    @GetMapping
    public CompletableFuture<List<MealPlanDto>> weeks(@PathVariable int userId) {
        return service.weeks(userId)
                .thenApply(mapper::toDtos);
    }
}