package org.example.novyru.ServiceTests;

import jakarta.persistence.EntityManager;
import org.example.novyru.Domain.Interfaces.Repositories.IFavoriteRecipeRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:favorite_repository_tests",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Transactional
class FavoriteRecipeServiceTest {

    private static final int USER_ID = 101;
    private static final int OTHER_USER_ID = 102;
    private static final int RECIPE_ID = 42;
    private static final int LOWER_RECIPE_ID = 7;

    private static final String RECIPE_JSON =
            "{\"id\":42,\"name\":\"Tomato soup\"}";
    private static final String UPDATED_RECIPE_JSON =
            "{\"id\":42,\"name\":\"Roasted tomato soup\"}";
    private static final String LOWER_RECIPE_JSON =
            "{\"id\":7,\"name\":\"Carrot soup\"}";
    private static final String OTHER_USER_RECIPE_JSON =
            "{\"id\":42,\"name\":\"Tomato soup with basil\"}";

    @Autowired
    private IFavoriteRecipeRepository repository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void addsReadsAndRemovesFavorite() {
        assertTrue(repository.addFavorite(USER_ID, RECIPE_ID, RECIPE_JSON));
        flushAndClear();

        assertTrue(repository.isFavorite(USER_ID, RECIPE_ID));
        assertEquals(List.of(RECIPE_ID), repository.findFavoriteRecipeIdsByUserId(USER_ID));
        assertEquals(List.of(RECIPE_JSON), repository.findFavoriteRecipeJsonByUserId(USER_ID));

        assertTrue(repository.removeFavorite(USER_ID, RECIPE_ID));
        flushAndClear();

        assertFalse(repository.isFavorite(USER_ID, RECIPE_ID));
        assertTrue(repository.findFavoriteRecipeIdsByUserId(USER_ID).isEmpty());
        assertTrue(repository.findFavoriteRecipeJsonByUserId(USER_ID).isEmpty());
    }

    @Test
    void addingTheSameFavoriteUpdatesItsStoredJson() {
        assertTrue(repository.addFavorite(USER_ID, RECIPE_ID, RECIPE_JSON));
        flushAndClear();

        assertEquals(List.of(RECIPE_JSON), repository.findFavoriteRecipeJsonByUserId(USER_ID));

        assertTrue(repository.addFavorite(USER_ID, RECIPE_ID, UPDATED_RECIPE_JSON));
        flushAndClear();

        assertEquals(List.of(RECIPE_ID), repository.findFavoriteRecipeIdsByUserId(USER_ID));
        assertEquals(List.of(UPDATED_RECIPE_JSON), repository.findFavoriteRecipeJsonByUserId(USER_ID));
    }

    @Test
    void listsOnlyTheRequestedUsersFavoritesInRecipeIdOrder() {
        assertTrue(repository.addFavorite(USER_ID, RECIPE_ID, RECIPE_JSON));
        assertTrue(repository.addFavorite(USER_ID, LOWER_RECIPE_ID, LOWER_RECIPE_JSON));
        assertTrue(repository.addFavorite(OTHER_USER_ID, RECIPE_ID, OTHER_USER_RECIPE_JSON));
        flushAndClear();

        assertEquals(
                List.of(LOWER_RECIPE_ID, RECIPE_ID),
                repository.findFavoriteRecipeIdsByUserId(USER_ID)
        );
        assertEquals(
                List.of(LOWER_RECIPE_JSON, RECIPE_JSON),
                repository.findFavoriteRecipeJsonByUserId(USER_ID)
        );
        assertEquals(
                List.of(RECIPE_ID),
                repository.findFavoriteRecipeIdsByUserId(OTHER_USER_ID)
        );
        assertEquals(
                List.of(OTHER_USER_RECIPE_JSON),
                repository.findFavoriteRecipeJsonByUserId(OTHER_USER_ID)
        );
    }

    @Test
    void returnsFalseWhenRemovingAFavoriteOwnedByAnotherUser() {
        assertTrue(repository.addFavorite(OTHER_USER_ID, RECIPE_ID, OTHER_USER_RECIPE_JSON));
        flushAndClear();

        assertFalse(repository.removeFavorite(USER_ID, RECIPE_ID));
        assertTrue(repository.isFavorite(OTHER_USER_ID, RECIPE_ID));
    }

    @Test
    void returnsFalseAndEmptyListsForAUserWithoutFavorites() {
        assertFalse(repository.isFavorite(USER_ID, RECIPE_ID));
        assertTrue(repository.findFavoriteRecipeIdsByUserId(USER_ID).isEmpty());
        assertTrue(repository.findFavoriteRecipeJsonByUserId(USER_ID).isEmpty());
    }

    @Test
    void includesFavoritesWithNullJsonInIdsButOmitsThemFromJsonResults() {
        assertTrue(repository.addFavorite(USER_ID, LOWER_RECIPE_ID, null));
        assertTrue(repository.addFavorite(USER_ID, RECIPE_ID, RECIPE_JSON));
        flushAndClear();

        assertEquals(
                List.of(LOWER_RECIPE_ID, RECIPE_ID),
                repository.findFavoriteRecipeIdsByUserId(USER_ID)
        );
        assertEquals(
                List.of(RECIPE_JSON),
                repository.findFavoriteRecipeJsonByUserId(USER_ID)
        );
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}