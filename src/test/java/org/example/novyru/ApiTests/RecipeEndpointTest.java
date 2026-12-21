package org.example.novyru.ApiTests;

import org.example.novyru.Application.Controllers.RecipeController;
import org.example.novyru.Application.Controllers.FavoriteController;
import org.example.novyru.Application.DTOs.RecipeDto;
import org.example.novyru.Application.Services.RecipeService;
import org.example.novyru.Application.Services.FavoriteRecipeService;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class RecipeEndpointTest {

    @Mock
    private RecipeService recipes;

    @Mock
    private FavoriteRecipeService favorites;

    private MockMvc mvc;

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.standaloneSetup(
                new RecipeController(recipes),
                new FavoriteController(favorites)
        ).build();
    }

    @Test
    void recipesReturnExpectedJson() throws Exception {
        RecipeDto dto = new RecipeDto();
        dto.setId(42);
        dto.setName("Tomato soup");

        when(recipes.getRecipes())
                .thenReturn(CompletableFuture.completedFuture(List.of(dto)));

        var result = mvc.perform(get("/api/recipes"))
                .andExpect(request().asyncStarted())
                .andReturn();

        mvc.perform(asyncDispatch(result))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(42))
                .andExpect(jsonPath("$[0].name").value("Tomato soup"));
    }

    @Test
    void emptyRecipesReturnEmptyArray() throws Exception {
        when(recipes.getRecipes())
                .thenReturn(CompletableFuture.completedFuture(List.of()));

        var result = mvc.perform(get("/api/recipes"))
                .andExpect(request().asyncStarted())
                .andReturn();

        mvc.perform(asyncDispatch(result))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void fullFavoritesReturnNestedRecipeData() throws Exception {
        when(favorites.getFavoriteRecipes(1))
                .thenReturn(List.of(Map.of(
                        "id", 42,
                        "ingredients", List.of(
                                Map.of("name", "Tomato")
                        )
                )));

        var result = mvc.perform(get("/api/users/1/favorites/recipes"))
                .andExpect(request().asyncStarted())
                .andReturn();

        mvc.perform(asyncDispatch(result))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(42))
                .andExpect(jsonPath("$[0].ingredients[0].name")
                        .value("Tomato"));
    }

    @Test
    void noFavoritesReturnsEmptyArray() throws Exception {
        when(favorites.getFavoriteRecipes(1))
                .thenReturn(List.of());

        var result = mvc.perform(get("/api/users/1/favorites/recipes"))
                .andExpect(request().asyncStarted())
                .andReturn();

        mvc.perform(asyncDispatch(result))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }
}