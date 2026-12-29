package org.example.novyru.RepositoryTests;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.example.novyru.Domain.Interfaces.Repositories.IMealPlanRepository;
import org.example.novyru.Domain.Models.Ingredient;
import org.example.novyru.Domain.Models.MealPlan;
import org.example.novyru.Domain.Models.SavedWeek;
import org.example.novyru.Infrastructure.Entities.FavoriteEntity;
import org.example.novyru.Infrastructure.Entities.IngredientEntity;
import org.example.novyru.Infrastructure.Entities.MealPlanEntity;
import org.example.novyru.Infrastructure.Entities.RecipeEntity;
import org.example.novyru.Infrastructure.Entities.SavedWeekEntity;
import org.example.novyru.Infrastructure.Entities.UserEntity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.util.ReflectionTestUtils.setField;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:meal_plan_async_tests",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.sql.init.mode=never",
        "spring.flyway.enabled=false",
        "spring.liquibase.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class MealPlanRepositoryIntegrationTest {
    @Autowired
    private IMealPlanRepository repository;

    @PersistenceContext
    private EntityManager em;

    private int ownerId, otherId, noWeeksId;
    private int dinnerId, breakfastId, snackId, otherMealId, appleId;

    @BeforeAll
    void seedData(@Autowired TransactionTemplate transactions) {
        // Commit first so the repository's async thread can see the fixtures.
        transactions.executeWithoutResult(status -> {
            var owner = user("Alex");
            ownerId = Math.toIntExact(owner.getId());
            otherId = Math.toIntExact(user("Sam").getId());
            noWeeksId = Math.toIntExact(user("Kim").getId());

            var monday = LocalDate.of(2026, 12, 21);
            week(ownerId, monday, "Home");
            week(ownerId, monday.plusWeeks(1), "Holiday");
            week(ownerId, monday.plusWeeks(3), null);
            week(otherId, monday, "Other");

            var bread = new RecipeEntity();
            bread.setName("Bread");
            bread.setSource("API");
            bread.setExternalId("501");
            bread.setServings(2);
            bread.setInstructions(List.of("Mix", "Bake"));
            bread.setIngredients(new ArrayList<>(List.of(
                    ingredient("Flour", 300, "g"), ingredient("Water", 200, "ml"))));
            em.persist(bread);

            var apple = new RecipeEntity();
            apple.setName("Apple");
            apple.setSource("USER");
            apple.setCreatedBy(owner);
            apple.setInstructions(List.of());
            apple.setServings(1);
            apple.setIngredients(new ArrayList<>());
            em.persist(apple);
            appleId = apple.getId();

            // Insert Sunday first to distinguish meal ID ordering from date ordering.
            dinnerId = meal(ownerId, bread, monday.plusDays(6), MealPlan.MealType.DINNER, 4);
            breakfastId = meal(ownerId, bread, monday, MealPlan.MealType.BREAKFAST, 1);
            snackId = meal(ownerId, apple, monday.plusWeeks(1), MealPlan.MealType.SNACK, 1);
            otherMealId = meal(otherId, bread, monday, MealPlan.MealType.LUNCH, 2);
            meal(ownerId, apple, monday.plusWeeks(2), MealPlan.MealType.LUNCH, 1);
            meal(noWeeksId, bread, monday, MealPlan.MealType.DINNER, 2);
        });
    }

    @Test
    void userWithoutSavedWeeksGetsAnEmptyResultEvenWithMeals() throws Exception {
        assertTrue(findWeeks(noWeeksId).isEmpty());
    }

    @Test
    void returnsNewestWeekFirstAndKeepsEmptyWeeks() throws Exception {
        var weeks = findWeeks(ownerId);

        assertEquals(List.of(LocalDate.of(2027, 1, 11), LocalDate.of(2026, 12, 28),
                LocalDate.of(2026, 12, 21)), weeks.stream().map(SavedWeek::weekStart).toList());
        assertNull(weeks.getFirst().folderName());
        assertTrue(weeks.getFirst().meals().isEmpty());
        assertEquals("Home", weeks.getLast().folderName());
        assertNotNull(weeks.getLast().savedAt());
    }

    @Test
    void isolatesUsersWithTheSameWeekStartAndRecipe() throws Exception {
        var weeks = findWeeks(otherId);

        assertEquals(1, weeks.size());
        var week = weeks.getFirst();
        assertEquals(otherId, week.userId());
        assertEquals("Other", week.folderName());
        assertEquals(List.of(otherMealId), ids(week));
        assertEquals(otherId, week.meals().getFirst().userId());
    }

    @Test
    void separatesSundayFromNextMondayAndSkipsUnsavedWeek() throws Exception {
        var weeks = findWeeks(ownerId);

        assertEquals(List.of(dinnerId, breakfastId), ids(weeks.getLast()));
        assertEquals(List.of(snackId), ids(weeks.get(1)));
        assertEquals(LocalDate.of(2026, 12, 28), weeks.get(1).meals().getFirst().mealDate());
        assertEquals(3L, weeks.stream().flatMap(w -> w.meals().stream()).count());
    }

    @Test
    void joinsIngredientsOncePerMealAndPreservesPlannedServings() throws Exception {
        var meals = findWeeks(ownerId).getLast().meals();

        assertEquals(2, meals.size());
        var first = meals.getFirst();
        assertEquals(4, first.servings());
        assertEquals(1, meals.getLast().servings());
        assertEquals(2, first.recipe().getServings());
        assertEquals(MealPlan.MealType.DINNER, first.mealType());
        for (var meal : meals) {
            assertEquals(501, meal.recipe().getId());
            assertEquals(List.of("Mix", "Bake"), meal.recipe().getInstructions());
            assertEquals(List.of("Flour", "Water"), meal.recipe().getIngredients()
                    .stream().map(Ingredient::getName).toList());
        }
    }

    @Test
    void leftJoinKeepsLocalRecipeWithoutIngredients() throws Exception {
        var meal = findWeeks(ownerId).get(1).meals().getFirst();

        assertEquals(MealPlan.MealType.SNACK, meal.mealType());
        assertEquals(appleId, meal.recipe().getId());
        assertEquals("Apple", meal.recipe().getName());
        assertTrue(meal.recipe().getIngredients().isEmpty());
    }

    private List<SavedWeek> findWeeks(int userId) throws Exception {
        return repository.findWeeks(userId).get(10, TimeUnit.SECONDS);
    }

    private List<Integer> ids(SavedWeek week) {
        return week.meals().stream().map(MealPlan::id).toList();
    }

    private UserEntity user(String name) {
        var user = new UserEntity();
        user.setName(name);
        user.setEmail(name + "@example.test");
        user.setPasswordHash("test-only");
        em.persist(user);
        return user;
    }

    private IngredientEntity ingredient(String name, double quantity, String unit) {
        var ingredient = new IngredientEntity();
        ingredient.setName(name);
        ingredient.setQuantity(quantity);
        ingredient.setUnit(unit);
        return ingredient;
    }

    @Test
    void addsFavoriteTwiceToOneNewWeek(@Autowired TransactionTemplate transactions)
            throws Exception {
        var monday = LocalDate.of(2026, 12, 21);
        int userId = transactions.execute(status -> {
            var owner = user("Robin");
            int id = Math.toIntExact(owner.getId());
            em.persist(new FavoriteEntity(id, 888,
                    """
                    {"id":888,"name":"Soup","servings":3,"instructions":["Stir"]}
                    """));
            return id;
        });

        var first = repository.add(userId, 888, MealPlan.RecipeSource.API,
                monday.plusDays(6), MealPlan.MealType.DINNER).orElseThrow();
        var second = repository.add(userId, 888, MealPlan.RecipeSource.API,
                monday, MealPlan.MealType.LUNCH).orElseThrow();
        var weeks = findWeeks(userId);
        assertEquals(1, weeks.size());
        assertEquals(monday, weeks.getFirst().weekStart());
        assertEquals(List.of(first.id(), second.id()), ids(weeks.getFirst()));
        var saved = weeks.getFirst().meals().getFirst();
        assertEquals(888, saved.recipe().getId());
        assertEquals(3, saved.servings());
        assertEquals(monday.plusDays(6), saved.mealDate());
        assertTrue(repository.add(otherId, 888, MealPlan.RecipeSource.API,
                monday, MealPlan.MealType.LUNCH).isEmpty());
    }

    @Test
    void sameNumericIdResolvesToDifferentRecipesAcrossWeekBoundary(@Autowired TransactionTemplate transactions) {
        transactions.executeWithoutResult(status -> {
            var sunday = LocalDate.of(2027, 3, 28);
            em.persist(new FavoriteEntity(ownerId, appleId,
                    """
                    {"id":%d,"name":"Soup","instructions":["Stir"],"servings":0}
                    """.formatted(appleId)));

            var favorite = repository.add(ownerId, appleId, MealPlan.RecipeSource.API,
                    sunday, MealPlan.MealType.DINNER).orElseThrow();
            var personal = repository.add(ownerId, appleId, MealPlan.RecipeSource.USER,
                    sunday.plusDays(1), MealPlan.MealType.BREAKFAST).orElseThrow();
            em.flush();
            em.clear();

            var dinner = em.find(MealPlanEntity.class, favorite.id());
            var breakfast = em.find(MealPlanEntity.class, personal.id());
            assertEquals("Soup", dinner.getRecipe().getName());
            assertEquals(1, dinner.getServings());
            assertEquals("Apple", breakfast.getRecipe().getName());
            assertNotEquals(dinner.getRecipe().getId(), breakfast.getRecipe().getId());
            assertNotNull(em.find(SavedWeekEntity.class, new SavedWeekEntity.Key(ownerId, sunday.minusDays(6))));
            assertNotNull(em.find(SavedWeekEntity.class, new SavedWeekEntity.Key(ownerId, sunday.plusDays(1))));
            status.setRollbackOnly();
        });
    }

    @Test
    void missingFavoriteDoesNotCreateAnEmptyWeek(@Autowired TransactionTemplate transactions) {
        transactions.executeWithoutResult(status -> {
            var monday = LocalDate.of(2027, 3, 22);
            assertTrue(repository.add(noWeeksId, 501, MealPlan.RecipeSource.API,
                    monday, MealPlan.MealType.DINNER).isEmpty());
            em.flush();
            assertNull(em.find(SavedWeekEntity.class, new SavedWeekEntity.Key(noWeeksId, monday)));
            status.setRollbackOnly();
        });
    }

    @Test
    void onlyOwnerCanAddPersonalRecipe(@Autowired TransactionTemplate transactions) {
        transactions.executeWithoutResult(status -> {
            var date = LocalDate.of(2026, 12, 23);
            assertTrue(repository.add(otherId, appleId, MealPlan.RecipeSource.USER,
                    date, MealPlan.MealType.SNACK).isEmpty());
            var meal = repository.add(ownerId, appleId, MealPlan.RecipeSource.USER,
                    date, MealPlan.MealType.SNACK).orElseThrow();
            assertEquals(appleId, meal.recipe().getId());
            assertEquals("Home", em.find(SavedWeekEntity.class,
                    new SavedWeekEntity.Key(ownerId, date.minusDays(2))).getFolderName());
            status.setRollbackOnly();
        });
    }

    private void week(int userId, LocalDate start, String name) {
        var week = new SavedWeekEntity();
        setField(week, "id", new SavedWeekEntity.Key(userId, start));
        setField(week, "folderName", name);
        setField(week, "savedAt", Instant.parse("2026-12-19T13:00:00Z"));
        em.persist(week);
    }

    private int meal(int userId, RecipeEntity recipe, LocalDate day,
                     MealPlan.MealType type, int servings) {
        var meal = new MealPlanEntity();
        setField(meal, "userId", userId);
        setField(meal, "recipe", recipe);
        setField(meal, "mealDate", day);
        setField(meal, "mealType", type);
        setField(meal, "servings", servings);
        em.persist(meal);
        return meal.getId();
    }
}
