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

        assertEquals(0L, countRows(RecipeEntity.class));
        assertEquals(0L, countRows(IngredientEntity.class));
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

    // Delete a personal recipe and its ingredients
    @Test
    @Order(5)
    void ownerDeletesRecipeAndIngredientsButKeepsAccount() {
        int ownerId = saveUser("owner@example.test");
        int recipeId = savePersonalRecipe(ownerId, "Pasta");
        var ingredientIds = ingredientIdsFor(recipeId);

        boolean deleted = repository.deletePersonal(ownerId, recipeId);

        // Bulk deletes bypass JPA's persistence context. Read fresh database state.
        em.clear();
        assertTrue(deleted);
        assertNull(em.find(RecipeEntity.class, recipeId));
        for (int ingredientId : ingredientIds) {
            assertNull(em.find(IngredientEntity.class, ingredientId));
        }
        assertNotNull(em.find(UserEntity.class, (long) ownerId));
        assertTrue(repository.findCreatedRecipesByUserId(ownerId).isEmpty());
    }

    @Test
    @Order(6)
    void deletesOnlyTheSelectedRecipe() {
        int ownerId = saveUser("owner@example.test");
        int otherId = saveUser("other@example.test");
        int pastaId = savePersonalRecipe(ownerId, "Pasta");
        int soupId = savePersonalRecipe(ownerId, "Soup");
        int saladId = savePersonalRecipe(otherId, "Salad");
        var soupIngredients = ingredientIdsFor(soupId);
        var saladIngredients = ingredientIdsFor(saladId);

        boolean deleted = repository.deletePersonal(ownerId, pastaId);

        em.clear();
        assertTrue(deleted);
        assertNull(em.find(RecipeEntity.class, pastaId));
        assertEquals(soupIngredients, ingredientIdsFor(soupId));
        assertEquals(saladIngredients, ingredientIdsFor(saladId));
    }

    @Test
    @Order(7)
    void anotherUserCannotDeleteTheRecipe() {
        int ownerId = saveUser("owner@example.test");
        int otherId = saveUser("other@example.test");
        int recipeId = savePersonalRecipe(ownerId, "Pasta");
        var ingredientIds = ingredientIdsFor(recipeId);

        boolean deleted = repository.deletePersonal(otherId, recipeId);

        em.clear();
        assertFalse(deleted);
        assertEquals(ingredientIds, ingredientIdsFor(recipeId));
    }

    @Test
    @Order(8)
    void unknownRecipeReturnsFalseWithoutDeletingExistingRecipe() {
        int ownerId = saveUser("owner@example.test");
        int recipeId = savePersonalRecipe(ownerId, "Pasta");

        boolean deleted = repository.deletePersonal(ownerId, Integer.MAX_VALUE);

        em.clear();
        assertFalse(deleted);
        assertNotNull(em.find(RecipeEntity.class, recipeId));
    }

    @Test
    @Order(9)
    void deletingTheSameRecipeTwiceReturnsFalseTheSecondTime() {
        int ownerId = saveUser("owner@example.test");
        int recipeId = savePersonalRecipe(ownerId, "Pasta");

        assertTrue(repository.deletePersonal(ownerId, recipeId));
        assertFalse(repository.deletePersonal(ownerId, recipeId));

        em.clear();
        assertNull(em.find(RecipeEntity.class, recipeId));
    }

    @Test
    @Order(10)
    void cannotDeleteAnExternalRecipe() {
        int userId = saveUser("owner@example.test");
        var external = new RecipeEntity();
        external.setName("External soup");
        external.setSource("API");
        external.setExternalId("external-42");
        external.setServings(2);
        external.setInstructions(List.of("Blend the soup."));
        em.persist(external);
        em.flush();
        int recipeId = external.getId();
        em.clear();

        boolean deleted = repository.deletePersonal(userId, recipeId);

        em.clear();
        assertFalse(deleted);
        RecipeEntity saved = em.find(RecipeEntity.class, recipeId);
        assertNotNull(saved);
        assertEquals("external-42", saved.getExternalId());
    }

    // Edit a personal recipe
    @Test
    @Order(11)
    void ownerUpdatesRecipeAndReplacesIngredientsWithoutChangingOwnership() {
        int owner = saveUser("owner@example.test");
        int id = savePersonalRecipe(owner, "Pasta");
        var oldIds = ingredientIdsFor(id);
        var original = em.find(RecipeEntity.class, id);
        original.setCookTime(18);
        original.setImageUrl("soup.jpg");
        em.flush();
        em.clear();

        Recipe changes = recipe("Tomato soup");
        changes.setDescription("Quick lunch");
        changes.setDifficulty("Medium");
        changes.setMealType("Lunch");
        changes.setPrepTime(12);
        changes.setServings(4);
        changes.setInstructions(List.of("Chop", "Blend"));
        changes.setIngredients(List.of(ingredient("Tomato", 2.5, "kg")));

        assertTrue(repository.updatePersonal(owner, id, changes));
        em.flush();
        em.clear();

        RecipeEntity saved = em.find(RecipeEntity.class, id);
        assertEquals((long) owner, saved.getCreatedBy().getId().longValue());
        assertEquals("USER", saved.getSource());
        assertNull(saved.getExternalId());
        assertEquals(18, saved.getCookTime());
        assertEquals("soup.jpg", saved.getImageUrl());
        assertEquals("Tomato soup", saved.getName());
        assertEquals("Quick lunch", saved.getDescription());
        assertEquals("Medium", saved.getDifficulty());
        assertEquals("Lunch", saved.getMealType());
        assertEquals(12, saved.getPrepTime());
        assertEquals(4, saved.getServings());
        assertEquals(changes.getInstructions(), saved.getInstructions());
        assertEquals(1, saved.getIngredients().size());
        var tomato = saved.getIngredients().getFirst();
        assertEquals("Tomato", tomato.getName());
        assertEquals(2.5, tomato.getQuantity());
        assertEquals("kg", tomato.getUnit());
        for (int oldId : oldIds) {
            assertNull(em.find(IngredientEntity.class, oldId));
        }
        assertEquals(1L, countRows(RecipeEntity.class));
    }

    @Test
    @Order(12)
    void anotherUserCannotEditRecipeOrIngredients() {
        int owner = saveUser("owner@example.test");
        int other = saveUser("other@example.test");
        int id = savePersonalRecipe(owner, "Pasta");
        var originalIds = ingredientIdsFor(id);

        assertFalse(repository.updatePersonal(other, id, recipe("Changed")));
        em.flush();
        em.clear();

        assertEquals("Pasta", em.find(RecipeEntity.class, id).getName());
        assertEquals(originalIds, ingredientIdsFor(id));
    }

    @Test
    @Order(13)
    void editingMissingRecipeDoesNotInsertAnything() {
        int owner = saveUser("owner@example.test");
        assertFalse(repository.updatePersonal(owner, Integer.MAX_VALUE, recipe("New")));
        em.flush();
        assertEquals(0L, countRows(RecipeEntity.class));
        assertEquals(0L, countRows(IngredientEntity.class));
    }

    @Test
    @Order(14)
    void cannotEditAnExternalRecipe() {
        int owner = saveUser("owner@example.test");
        var external = new RecipeEntity();
        external.setSource("API");
        external.setExternalId("external-42");
        external.setName("External soup");
        external.setServings(1);
        external.setInstructions(List.of("Blend"));
        em.persist(external);
        em.flush();
        int id = external.getId();
        em.clear();

        assertFalse(repository.updatePersonal(owner, id, recipe("Changed")));
        em.flush();
        em.clear();
        assertEquals("External soup", em.find(RecipeEntity.class, id).getName());
    }

    @Test
    @Order(15)
    void repeatedEditsKeepOtherRecipesAndDoNotAccumulateIngredients() {
        int owner = saveUser("owner@example.test");
        int id = savePersonalRecipe(owner, "Pasta");
        int other = savePersonalRecipe(owner, "Soup");
        var otherIds = ingredientIdsFor(other);
        for (String name : List.of("First edit", "Second edit")) {
            assertTrue(repository.updatePersonal(owner, id, recipe(name)));
            em.flush();
            em.clear();
        }
        assertEquals("Second edit", em.find(RecipeEntity.class, id).getName());
        assertEquals(otherIds, ingredientIdsFor(other));
        assertEquals(4L, countRows(IngredientEntity.class));
    }

    private int savePersonalRecipe(int ownerId, String name) {
        int id = repository.createPersonal(ownerId, recipe(name)).orElseThrow();
        em.flush();
        em.clear();
        return id;
    }

    private List<Integer> ingredientIdsFor(int recipeId) {
        RecipeEntity saved = em.find(RecipeEntity.class, recipeId);
        assertNotNull(saved);
        assertEquals(2, saved.getIngredients().size());
        return saved.getIngredients().stream().map(IngredientEntity::getId).toList();
    }

    private long countRows(Class<?> entityType) {
        var cb = em.getCriteriaBuilder();
        var query = cb.createQuery(Long.class);
        var root = query.from(entityType);
        query.select(cb.count(root));
        return em.createQuery(query).getSingleResult();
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