package org.example.novyru.ApiTests;

import org.example.novyru.Application.Controllers.RecipeController;
import org.example.novyru.Application.DTOs.RecipeDto;
import org.example.novyru.Application.DTOs.RecipeResponseDto;
import org.example.novyru.Application.Services.RecipeService;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RecipeControllerTest {

    private final RecipeService recipeService = mock(RecipeService.class);
    private final RecipeController controller = new RecipeController(recipeService);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(controller).build();

    @Test
    void getRecipes_ShouldReturnRecipes() {
        // Arrange
        RecipeDto recipe = new RecipeDto();
        recipe.setId(42);
        recipe.setName("Tomato soup");
        List<RecipeDto> recipes = List.of(recipe);
        when(recipeService.getRecipes())
                .thenReturn(CompletableFuture.completedFuture(recipes));

        // Act
        List<RecipeDto> result = controller.getRecipes().join();

        // Assert
        assertEquals(recipes, result);
    }

    @Test
    void getRecipesPage_WithValidParameters_ShouldReturnPage() {
        // Arrange
        RecipeResponseDto page = new RecipeResponseDto();
        RecipeDto recipe = new RecipeDto();
        recipe.setId(42);
        page.setData(List.of(recipe));

        RecipeResponseDto.PaginationMeta meta = new RecipeResponseDto.PaginationMeta();
        meta.setCurrentPage(2);
        meta.setPerPage(100);
        page.setMeta(meta);

        when(recipeService.getRecipesPage(2, 100))
                .thenReturn(CompletableFuture.completedFuture(page));

        // Act
        RecipeResponseDto result = controller.getRecipesPage(2, 100).join();

        // Assert
        assertSame(page, result);
    }

    @Test
    void getRecipesPage_WithInvalidPage_ShouldReturn400() throws Exception {
        mvc.perform(get("/api/recipes").param("page", "0").param("per_page", "9"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(recipeService);
    }

    @Test
    void getRecipesPage_WithTooFewRecipesPerPage_ShouldReturn400() throws Exception {
        mvc.perform(get("/api/recipes").param("page", "1").param("per_page", "0"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(recipeService);
    }

    @Test
    void getRecipesPage_WithTooManyRecipesPerPage_ShouldReturn400() throws Exception {
        mvc.perform(get("/api/recipes").param("page", "1").param("per_page", "101"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(recipeService);
    }

    @Test
    void getRecipesPage_WithoutPerPage_ShouldDefaultToNine() throws Exception {
        RecipeResponseDto page = new RecipeResponseDto();
        when(recipeService.getRecipesPage(1, 9))
                .thenReturn(CompletableFuture.completedFuture(page));

        var result = mvc.perform(get("/api/recipes").param("page", "1"))
                .andExpect(request().asyncStarted())
                .andReturn();

        mvc.perform(asyncDispatch(result)).andExpect(status().isOk());
        verify(recipeService).getRecipesPage(1, 9);
    }
}
