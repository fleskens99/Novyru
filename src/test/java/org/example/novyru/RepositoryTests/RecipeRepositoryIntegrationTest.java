package org.example.novyru.RepositoryTests;

import jakarta.persistence.EntityManager;
import org.example.novyru.Domain.Interfaces.Repositories.IRecipeRepository;
import org.example.novyru.Domain.Models.Ingredient;
import org.example.novyru.Domain.Models.Recipe;
import org.example.novyru.Infrastructure.Entities.IngredientEntity;
import org.example.novyru.Infrastructure.Entities.RecipeEntity;
import org.example.novyru.Infrastructure.Entities.UserEntity;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:personal_recipe_repository",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Transactional
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class RecipeRepositoryIntegrationTest {

    @Autowired
    private IRecipeRepository repository;

    @Autowired
    private EntityManager em;

    // Happy flow: Save a personal recipe with ingredients
    @Test
    @Order(1)
    void savesRecipeWithOwnerAndIngredientsAndReadsItBack() {

        // Arrange
        int ownerId = saveUser("owner@example.test");
        Recipe recipe = recipe("Pasta");

        // Act
        int id = repository.createPersonal(ownerId, recipe)
                .orElseThrow();

        em.flush();
        em.clear();

        // Assert
        assertTrue(id > 0);

        RecipeEntity saved = em.find(RecipeEntity.class, id);

        assertNotNull(saved);
        assertEquals((long) ownerId, saved.getCreatedBy().getId().longValue());
        assertEquals("USER", saved.getSource());
        assertNull(saved.getExternalId());

        em.clear();

        var results = repository.findCreatedRecipesByUserId(ownerId);

        assertEquals(1, results.size());

        Recipe loaded = results.getFirst();

        assertEquals(id, loaded.getId());
        assertEquals("Pasta", loaded.getName());
        assertEquals(recipe.getInstructions(), loaded.getInstructions());
        assertEquals(2, loaded.getIngredients().size());

        var pasta = loaded.getIngredients().getFirst();

        assertTrue(pasta.getId() > 0);
        assertEquals("Pasta", pasta.getName());
        assertEquals(200.0, pasta.getQuantity());
        assertEquals("g", pasta.getUnit());

        assertEquals(
                "Water",
                loaded.getIngredients().getLast().getName()
        );
    }

    // Unhappy flow: User does not exist
    @Test
    @Order(2)
    void missingOwnerReturnsEmptyAndWritesNothing() {

        // Arrange
        Recipe recipe = recipe("Pasta");

        // Act
        var result = repository.createPersonal(-1, recipe);

        em.flush();

        // Assert
        assertTrue(result.isEmpty());

        assertTrue(
                em.createQuery(
                        "select r from RecipeEntity r",
                        RecipeEntity.class
                ).getResultList().isEmpty()
        );

        assertTrue(
                em.createQuery(
                        "select i from IngredientEntity i",
                        IngredientEntity.class
                ).getResultList().isEmpty()
        );
    }

    // Only return recipes belonging to the correct user
    @Test
    @Order(3)
    void returnsOnlyOwnersRecipesInIdOrderWithoutDuplicates() {

        // Arrange
        int owner = saveUser("owner@example.test");
        int other = saveUser("other@example.test");

        int first = repository.createPersonal(
                owner,
                recipe("Ziti")
        ).orElseThrow();

        repository.createPersonal(
                other,
                recipe("Soup")
        ).orElseThrow();

        int second = repository.createPersonal(
                owner,
                recipe("Alfredo")
        ).orElseThrow();

        em.flush();
        em.clear();

        // Act
        var recipes = repository.findCreatedRecipesByUserId(owner);

        // Assert
        assertEquals(2, recipes.size());

        assertEquals(
                List.of(first, second),
                recipes.stream().map(Recipe::getId).toList()
        );
    }

    // User exists but has no personal recipes
    @Test
    @Order(4)
    void returnsEmptyListForUserWithNoRecipes() {

        // Arrange
        int owner = saveUser("owner@example.test");

        // Act
        var recipes = repository.findCreatedRecipesByUserId(owner);

        // Assert
        assertTrue(recipes.isEmpty());
    }

    // Helper method to create and save a test user
    private int saveUser(String email) {

        var user = new UserEntity();

        user.setName("Alex");
        user.setEmail(email);
        user.setPasswordHash("test-hash");

        em.persist(user);

        return user.getId().intValue();
    }

    // Helper method to create a test recipe
    private Recipe recipe(String name) {

        var recipe = new Recipe();

        recipe.setName(name);
        recipe.setServings(2);

        recipe.setInstructions(
                List.of(
                        "Boil water.",
                        "Add pasta."
                )
        );

        recipe.setIngredients(
                List.of(
                        ingredient("Pasta", 200, "g"),
                        ingredient("Water", 1, "L")
                )
        );

        return recipe;
    }

    // Helper method to create a test ingredient
    private Ingredient ingredient(
            String name,
            double quantity,
            String unit
    ) {

        var ingredient = new Ingredient();

        ingredient.setName(name);
        ingredient.setQuantity(quantity);
        ingredient.setUnit(unit);

        return ingredient;
    }
}