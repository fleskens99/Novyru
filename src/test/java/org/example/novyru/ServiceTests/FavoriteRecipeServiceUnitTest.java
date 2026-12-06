package org.example.novyru.ServiceTests;

import org.example.novyru.Application.Services.*;
import org.example.novyru.Domain.Interfaces.Repositories.IFavoriteRecipeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FavoriteRecipeServiceUnitTest {
    @Mock private IFavoriteRecipeRepository repository;
    @Mock private ExternalRecipeService external;
    @InjectMocks private FavoriteRecipeService service;
    private final Map<String,Object> recipe = Map.of("id",42,"name","Tomato soup");

    @Test void savesFetchedRecipeAsJson() {
        when(external.getRecipeById(42)).thenReturn(recipe);
        when(repository.addFavorite(eq(1),eq(42),anyString())).thenReturn(true);
        service.addFavorite(1,42);
        ArgumentCaptor<String> json = ArgumentCaptor.forClass(String.class);
        verify(repository).addFavorite(eq(1),eq(42),json.capture());
        assertEquals(recipe,JsonMapper.builder().build().readValue(json.getValue(),Map.class));
    }
    @Test void throwsWhenSaveFails() {
        when(external.getRecipeById(42)).thenReturn(recipe);
        when(repository.addFavorite(eq(1),eq(42),anyString())).thenReturn(false);
        assertEquals("Failed to add favorite recipe.",assertThrows(RuntimeException.class,()->service.addFavorite(1,42)).getMessage());
    }
    @Test void externalFailureDoesNotSave() {
        var failure = new IllegalStateException("Provider unavailable");
        when(external.getRecipeById(42)).thenThrow(failure);
        assertSame(failure,assertThrows(IllegalStateException.class,()->service.addFavorite(1,42)));
        verifyNoInteractions(repository);
    }
    @Test void removesFavorite() {
        when(repository.removeFavorite(1,42)).thenReturn(true);
        assertDoesNotThrow(()->service.removeFavorite(1,42));
        verify(repository).removeFavorite(1,42);
    }
    @Test void throwsWhenRemoveFails() {
        when(repository.removeFavorite(1,42)).thenReturn(false);
        assertEquals("Failed to remove favorite recipe.",assertThrows(RuntimeException.class,()->service.removeFavorite(1,42)).getMessage());
    }
    @Test void checksFavoriteStatus() {
        when(repository.isFavorite(1,42)).thenReturn(true);
        when(repository.isFavorite(1,43)).thenReturn(false);
        assertTrue(service.isFavorite(1,42));
        assertFalse(service.isFavorite(1,43));
    }
    @Test void returnsIdsAndEmptyList() {
        when(repository.findFavoriteRecipeIdsByUserId(1)).thenReturn(List.of(42,43));
        when(repository.findFavoriteRecipeIdsByUserId(2)).thenReturn(List.of());
        assertEquals(List.of(42,43),service.getFavoriteRecipeIds(1));
        assertTrue(service.getFavoriteRecipeIds(2).isEmpty());
    }
    @Test void returnsDeserializedRecipesAndEmptyList() {
        when(repository.findFavoriteRecipeJsonByUserId(1)).thenReturn(List.of("{\"id\":42,\"name\":\"Tomato soup\"}"));
        when(repository.findFavoriteRecipeJsonByUserId(2)).thenReturn(List.of());
        assertEquals(List.of(recipe),service.getFavoriteRecipes(1));
        assertTrue(service.getFavoriteRecipes(2).isEmpty());
    }
}
