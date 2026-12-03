package org.example.novyru.RepositoryTests;

import org.example.novyru.Domain.Interfaces.Repositories.IFavoriteRecipeRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:favorite_repository_tests",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class FavoriteRecipeRepositoryIntegrationTest {

    private static final int USER_ID = 101;
    private static final int RECIPE_ID = 42;

    @Autowired
    private IFavoriteRecipeRepository repository;

    @AfterEach
    void removeTestFavorite() {
        repository.removeFavorite(USER_ID, RECIPE_ID);
    }

    @Test
    void addingTheSameFavoriteUpdatesItsStoredJson() {
        String originalJson = """
                {"id":42,"name":"Tomato soup"}
                """;
        String updatedJson = """
                {"id":42,"name":"Roasted tomato soup"}
                """;

        assertTrue(repository.addFavorite(USER_ID, RECIPE_ID, originalJson));
        assertEquals(
                List.of(originalJson),
                repository.findFavoriteRecipeJsonByUserId(USER_ID)
        );

        assertTrue(repository.addFavorite(USER_ID, RECIPE_ID, updatedJson));
        assertEquals(List.of(RECIPE_ID), repository.findFavoriteRecipeIdsByUserId(USER_ID));
        assertEquals(
                List.of(updatedJson),
                repository.findFavoriteRecipeJsonByUserId(USER_ID)
        );
    }
}