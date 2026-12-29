package org.example.novyru.ServiceTests;

import org.example.novyru.Application.Services.MealPlanService;
import org.example.novyru.Domain.Interfaces.Repositories.IMealPlanRepository;
import org.example.novyru.Domain.Models.MealPlan;
import org.example.novyru.Domain.Models.MealPlan.MealType;
import org.example.novyru.Domain.Models.MealPlan.RecipeSource;
import org.example.novyru.Domain.Models.Recipe;
import org.example.novyru.Domain.Models.SavedWeek;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@Timeout(10)
class MealPlanServiceTest {
    private final IMealPlanRepository plans = mock(IMealPlanRepository.class);
    private final MealPlanService service = new MealPlanService(plans);

    private static final LocalDate DATE = LocalDate.of(2027, 3, 28);

    @Test
    void returnsTheSavedEntryForEachRecipeSource() {
        for (var source : RecipeSource.values()) {
            var saved = new MealPlan(12, 1, new Recipe(), DATE, MealType.SNACK, 2);
            when(plans.add(1, 7, source, DATE, MealType.SNACK)).thenReturn(Optional.of(saved));

            assertSame(saved, service.add(1, 7, source, DATE, MealType.SNACK));
            verify(plans).add(1, 7, source, DATE, MealType.SNACK);
        }
    }

    @Test
    void missingOrInaccessibleRecipeReturns404() {
        when(plans.add(1, 7, RecipeSource.USER, DATE, MealType.LUNCH)).thenReturn(Optional.empty());

        var error = assertThrows(ResponseStatusException.class,
                () -> service.add(1, 7, RecipeSource.USER, DATE, MealType.LUNCH));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void rejectsInvalidIdsBeforeSaving(int invalid) {
        assertInvalid(invalid, 7, RecipeSource.USER, DATE, MealType.DINNER);
        assertInvalid(1, invalid, RecipeSource.API, DATE, MealType.DINNER);
    }

    @Test
    void requiresSourceDateAndMealTypeBeforeSaving() {
        assertInvalid(1, 7, null, DATE, MealType.BREAKFAST);
        assertInvalid(1, 7, RecipeSource.API, null, MealType.BREAKFAST);
        assertInvalid(1, 7, RecipeSource.API, DATE, null);
    }

    private void assertInvalid(int userId, int recipeId, RecipeSource source, LocalDate date, MealType type) {
        var error = assertThrows(ResponseStatusException.class,
                () -> service.add(userId, recipeId, source, date, type));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verifyNoInteractions(plans);
    }

    @Test
    void returnsWeeksWhenRepositoryCompletes() throws Exception {
        var pending = new CompletableFuture<List<SavedWeek>>();
        when(plans.findWeeks(1)).thenReturn(pending);
        var weeks = List.of(new SavedWeek(1, LocalDate.of(2026, 12, 21),
                "Home", Instant.EPOCH, List.of()));

        var result = service.weeks(1);

        assertFalse(result.isDone());
        pending.complete(weeks);
        assertEquals(weeks, result.get(2, TimeUnit.SECONDS));
        verify(plans).findWeeks(1);
    }

    @Test
    void returnsEmptyListWhenNoWeeksExist() throws Exception {
        when(plans.findWeeks(42)).thenReturn(CompletableFuture.completedFuture(List.of()));

        assertTrue(service.weeks(42).get(2, TimeUnit.SECONDS).isEmpty());
        verify(plans).findWeeks(42);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void rejectsInvalidIdBeforeCallingRepository(int userId) {
        var error = assertThrows(ResponseStatusException.class, () -> service.weeks(userId));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        assertEquals("Invalid user ID", error.getReason());
        verifyNoInteractions(plans);
    }

    @Test
    void convertsAsyncFailureToInternalServerErrorAndPreservesCause() {
        var pending = new CompletableFuture<List<SavedWeek>>();
        when(plans.findWeeks(42)).thenReturn(pending);
        var failure = new IllegalStateException("Database unavailable");

        var result = service.weeks(42);
        pending.completeExceptionally(failure);

        var thrown = assertThrows(ExecutionException.class, () -> result.get(2, TimeUnit.SECONDS));
        var error = assertInstanceOf(ResponseStatusException.class, thrown.getCause());
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, error.getStatusCode());
        assertEquals("Failed to retrieve meal plan", error.getReason());
        assertSame(failure, error.getCause());
        verify(plans).findWeeks(42);
    }
}
