package org.example.novyru.ServiceTests;

import org.example.novyru.Application.DTOs.RecipeDto;
import org.example.novyru.Application.DTOs.RecipeResponseDto;
import org.example.novyru.Application.Services.ExternalRecipeService;
import org.example.novyru.Application.Services.RecipeService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RecipeServiceTest {

    private final ExternalRecipeService externalService = mock(ExternalRecipeService.class);
    private final RecipeService service = new RecipeService(externalService);

    @Test
    void returnsRecipesFromExternalService() {
        RecipeDto recipe = new RecipeDto();
        recipe.setId(42);
        recipe.setName("Tomato soup");
        List<RecipeDto> recipes = List.of(recipe);
        when(externalService.getRecipes()).thenReturn(recipes);

        assertEquals(recipes, service.getRecipes().join());
    }

    @Test
    void returnsEmptyListWhenExternalServiceHasNoRecipes() {
        when(externalService.getRecipes()).thenReturn(List.of());

        assertEquals(List.of(), service.getRecipes().join());
    }

    @Test
    void propagatesExternalServiceFailure() {
        IllegalStateException failure = new IllegalStateException("Provider unavailable");
        when(externalService.getRecipes()).thenThrow(failure);

        assertSame(failure, assertThrows(IllegalStateException.class, service::getRecipes));
    }

    @Test
    void returnsPaginatedRecipesFromExternalService() {
        // Arrange
        RecipeResponseDto response = new RecipeResponseDto();
        response.setData(List.of(new RecipeDto()));
        response.setMeta(new RecipeResponseDto.PaginationMeta());
        when(externalService.getRecipesPage(2, 9)).thenReturn(response);

        // Act & Assert
        assertEquals(response, service.getRecipesPage(2, 9).join());
    }

    @Test
    void propagatesPaginatedExternalServiceFailure() {
        // Arrange
        IllegalStateException failure = new IllegalStateException("Provider unavailable");
        when(externalService.getRecipesPage(2, 9)).thenThrow(failure);

        // Act & Assert
        assertSame(failure, assertThrows(
                IllegalStateException.class, () -> service.getRecipesPage(2, 9)));
    }
}
