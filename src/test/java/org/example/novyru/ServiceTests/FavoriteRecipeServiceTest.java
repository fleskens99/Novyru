package org.example.novyru.ServiceTests;

import org.example.novyru.Application.Services.ExternalRecipeService;
import org.example.novyru.Application.Services.FavoriteRecipeService;
import org.example.novyru.Domain.Interfaces.Repositories.IFavoriteRecipeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FavoriteRecipeServiceTest {

    private static final int USER_ID = 1;
    private static final int RECIPE_ID = 10;

    private static final Map<String, Object> EXAMPLE_RECIPE = Map.of(
            "id", RECIPE_ID,
            "name", "Chicken Pasta",
            "description", "A delicious pasta recipe",
            "difficulty", "Easy",
            "prep_time", 25,
            "ingredients", List.of("Chicken", "Pasta", "Tomato sauce"),
            "instructions", List.of(
                    "Cook the pasta",
                    "Cook the chicken",
                    "Mix everything together"
            )
    );

    @Mock
    private IFavoriteRecipeRepository favoriteRepository;

    @Mock
    private ExternalRecipeService externalRecipeService;

    private FavoriteRecipeService favoriteRecipeService;

    @BeforeEach
    void setUp() {
        favoriteRecipeService = new FavoriteRecipeService(
                favoriteRepository,
                externalRecipeService
        );
    }

    @Test
    void addFavorite_WithValidIds_ShouldAddSuccessfully() {
        when(externalRecipeService.getRecipeById(RECIPE_ID)).thenReturn(EXAMPLE_RECIPE);
        when(favoriteRepository.addFavorite(eq(USER_ID), eq(RECIPE_ID), anyString()))
                .thenReturn(true);

        assertDoesNotThrow(() -> favoriteRecipeService.addFavorite(USER_ID, RECIPE_ID));

        InOrder order = inOrder(externalRecipeService, favoriteRepository);
        order.verify(externalRecipeService).getRecipeById(RECIPE_ID);
        order.verify(favoriteRepository)
                .addFavorite(eq(USER_ID), eq(RECIPE_ID), anyString());
    }

    @Test
    void addFavorite_ShouldSaveCompleteRecipeAsJson() {
        when(externalRecipeService.getRecipeById(RECIPE_ID)).thenReturn(EXAMPLE_RECIPE);
        when(favoriteRepository.addFavorite(eq(USER_ID), eq(RECIPE_ID), anyString()))
                .thenReturn(true);

        favoriteRecipeService.addFavorite(USER_ID, RECIPE_ID);

        ArgumentCaptor<String> jsonCaptor = ArgumentCaptor.forClass(String.class);
        verify(favoriteRepository).addFavorite(eq(USER_ID), eq(RECIPE_ID), jsonCaptor.capture());

        String savedJson = jsonCaptor.getValue();
        assertNotNull(savedJson);
        assertTrue(savedJson.contains("\"id\":10"));
        assertTrue(savedJson.contains("\"Chicken Pasta\""));
        assertTrue(savedJson.contains("\"ingredients\""));
        assertTrue(savedJson.contains("\"instructions\""));
        assertTrue(savedJson.contains("\"prep_time\":25"));
    }

    @Test
    void addFavorite_WhenAlreadyExists_ShouldNotThrowIfUpsertSucceeds() {
        when(externalRecipeService.getRecipeById(RECIPE_ID)).thenReturn(EXAMPLE_RECIPE);
        when(favoriteRepository.addFavorite(eq(USER_ID), eq(RECIPE_ID), anyString()))
                .thenReturn(true);

        assertDoesNotThrow(() -> favoriteRecipeService.addFavorite(USER_ID, RECIPE_ID));
    }

    @Test
    void addFavorite_WhenRepositoryReturnsFalse_ShouldThrowException() {
        when(externalRecipeService.getRecipeById(RECIPE_ID)).thenReturn(EXAMPLE_RECIPE);
        when(favoriteRepository.addFavorite(eq(USER_ID), eq(RECIPE_ID), anyString()))
                .thenReturn(false);

        RuntimeException failure = assertThrows(
                RuntimeException.class,
                () -> favoriteRecipeService.addFavorite(USER_ID, RECIPE_ID)
        );

        assertEquals("Failed to add favorite recipe.", failure.getMessage());
    }

    @Test
    void addFavorite_WhenExternalApiFails_ShouldPropagateException() {
        RuntimeException apiError = new RuntimeException("External recipe API unavailable");
        when(externalRecipeService.getRecipeById(RECIPE_ID)).thenThrow(apiError);

        RuntimeException failure = assertThrows(
                RuntimeException.class,
                () -> favoriteRecipeService.addFavorite(USER_ID, RECIPE_ID)
        );

        assertSame(apiError, failure);
        verify(externalRecipeService).getRecipeById(RECIPE_ID);
        verifyNoInteractions(favoriteRepository);
    }

    @Test
    void removeFavorite_WhenExists_ShouldRemoveSuccessfully() {
        when(favoriteRepository.removeFavorite(USER_ID, RECIPE_ID)).thenReturn(true);

        assertDoesNotThrow(() -> favoriteRecipeService.removeFavorite(USER_ID, RECIPE_ID));

        verify(favoriteRepository).removeFavorite(USER_ID, RECIPE_ID);
        verifyNoInteractions(externalRecipeService);
    }

    @Test
    void removeFavorite_WhenNotFound_ShouldThrowException() {
        when(favoriteRepository.removeFavorite(USER_ID, RECIPE_ID)).thenReturn(false);

        RuntimeException failure = assertThrows(
                RuntimeException.class,
                () -> favoriteRecipeService.removeFavorite(USER_ID, RECIPE_ID)
        );

        assertEquals("Failed to remove favorite recipe.", failure.getMessage());
        verify(favoriteRepository).removeFavorite(USER_ID, RECIPE_ID);
    }

    @Test
    void isFavorite_WhenFavorited_ShouldReturnTrue() {
        when(favoriteRepository.isFavorite(USER_ID, RECIPE_ID)).thenReturn(true);

        assertTrue(favoriteRecipeService.isFavorite(USER_ID, RECIPE_ID));
        verify(favoriteRepository).isFavorite(USER_ID, RECIPE_ID);
    }

    @Test
    void isFavorite_WhenNotFavorited_ShouldReturnFalse() {
        when(favoriteRepository.isFavorite(USER_ID, RECIPE_ID)).thenReturn(false);

        assertFalse(favoriteRecipeService.isFavorite(USER_ID, RECIPE_ID));
        verify(favoriteRepository).isFavorite(USER_ID, RECIPE_ID);
    }

    @Test
    void getFavoriteRecipeIds_WhenFavoritesExist_ShouldReturnIds() {
        List<Integer> expectedIds = List.of(10, 20, 30);
        when(favoriteRepository.findFavoriteRecipeIdsByUserId(USER_ID)).thenReturn(expectedIds);

        assertEquals(expectedIds, favoriteRecipeService.getFavoriteRecipeIds(USER_ID));
        verify(favoriteRepository).findFavoriteRecipeIdsByUserId(USER_ID);
    }

    @Test
    void getFavoriteRecipeIds_WhenNoFavorites_ShouldReturnEmptyList() {
        when(favoriteRepository.findFavoriteRecipeIdsByUserId(USER_ID)).thenReturn(List.of());

        assertEquals(List.of(), favoriteRecipeService.getFavoriteRecipeIds(USER_ID));
        verify(favoriteRepository).findFavoriteRecipeIdsByUserId(USER_ID);
    }

    @Test
    void getFavoriteRecipes_WhenFavoritesExist_ShouldReturnRecipes() {
        String firstRecipeJson = """
                {"id": 10, "name": "Chicken Pasta", "prep_time": 25}
                """;
        String secondRecipeJson = """
                {"id": 20, "name": "Tomato Soup", "prep_time": 15}
                """;
        when(favoriteRepository.findFavoriteRecipeJsonByUserId(USER_ID))
                .thenReturn(List.of(firstRecipeJson, secondRecipeJson));

        List<Object> recipes = favoriteRecipeService.getFavoriteRecipes(USER_ID);

        assertEquals(2, recipes.size());
        Map<?, ?> firstRecipe = assertInstanceOf(Map.class, recipes.get(0));
        Map<?, ?> secondRecipe = assertInstanceOf(Map.class, recipes.get(1));
        assertEquals(10, firstRecipe.get("id"));
        assertEquals("Chicken Pasta", firstRecipe.get("name"));
        assertEquals(20, secondRecipe.get("id"));
        assertEquals("Tomato Soup", secondRecipe.get("name"));

        verify(favoriteRepository).findFavoriteRecipeJsonByUserId(USER_ID);
        verifyNoInteractions(externalRecipeService);
    }

    @Test
    void getFavoriteRecipes_WhenNoFavorites_ShouldReturnEmptyList() {
        when(favoriteRepository.findFavoriteRecipeJsonByUserId(USER_ID)).thenReturn(List.of());

        assertEquals(List.of(), favoriteRecipeService.getFavoriteRecipes(USER_ID));
        verify(favoriteRepository).findFavoriteRecipeJsonByUserId(USER_ID);
    }

    @Test
    void addFavorite_WhenDatabaseFails_ShouldPropagateException() {
        RuntimeException databaseError = new RuntimeException("Database unavailable");
        when(externalRecipeService.getRecipeById(RECIPE_ID)).thenReturn(EXAMPLE_RECIPE);
        when(favoriteRepository.addFavorite(eq(USER_ID), eq(RECIPE_ID), anyString()))
                .thenThrow(databaseError);

        RuntimeException failure = assertThrows(
                RuntimeException.class,
                () -> favoriteRecipeService.addFavorite(USER_ID, RECIPE_ID)
        );

        assertSame(databaseError, failure);
        verify(externalRecipeService).getRecipeById(RECIPE_ID);
        verify(favoriteRepository).addFavorite(eq(USER_ID), eq(RECIPE_ID), anyString());
    }

    @Test
    void removeFavorite_WhenDatabaseFails_ShouldPropagateException() {
        RuntimeException databaseError = new RuntimeException("Database unavailable");
        when(favoriteRepository.removeFavorite(USER_ID, RECIPE_ID)).thenThrow(databaseError);

        RuntimeException failure = assertThrows(
                RuntimeException.class,
                () -> favoriteRecipeService.removeFavorite(USER_ID, RECIPE_ID)
        );

        assertSame(databaseError, failure);
    }
}