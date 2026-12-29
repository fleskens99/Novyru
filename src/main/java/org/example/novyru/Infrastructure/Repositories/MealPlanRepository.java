package org.example.novyru.Infrastructure.Repositories;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.JoinType;
import lombok.RequiredArgsConstructor;
import org.example.novyru.Application.DTOs.RecipeDto;
import org.example.novyru.Application.Mappers.RecipeDtoMapper;
import org.example.novyru.Domain.Interfaces.Repositories.IMealPlanRepository;
import org.example.novyru.Domain.Models.MealPlan;
import org.example.novyru.Domain.Models.SavedWeek;
import org.example.novyru.Infrastructure.Entities.FavoriteEntity;
import org.example.novyru.Infrastructure.Entities.FavoriteIdEntity;
import org.example.novyru.Infrastructure.Entities.MealPlanEntity;
import org.example.novyru.Infrastructure.Entities.RecipeEntity;
import org.example.novyru.Infrastructure.Entities.SavedWeekEntity;
import org.example.novyru.Infrastructure.Entities.UserEntity;
import org.example.novyru.Infrastructure.Mappers.RecipeMapper;
import org.example.novyru.Infrastructure.Mappers.SavedWeekMapper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
public class MealPlanRepository implements IMealPlanRepository {

    @PersistenceContext
    private EntityManager entityManager;

    private final SavedWeekMapper savedWeekMapper;

    private final RecipeMapper recipeMapper;
    private final RecipeDtoMapper recipeDtoMapper;
    private final JsonMapper jsonMapper;

    @Override
    @Transactional
    public Optional<MealPlan> add(int userId, int recipeId, MealPlan.RecipeSource source,
                                  LocalDate date, MealPlan.MealType type) {
        // Serialize first additions to the same user's week.
        var user = entityManager.find(UserEntity.class, (long) userId, LockModeType.PESSIMISTIC_WRITE);
        if (user == null) {
            return Optional.empty();
        }

        RecipeEntity recipe = switch (source) {
            case USER -> entityManager.createQuery("""
                    select r from RecipeEntity r
                    where r.id = :id and r.createdBy = :owner and r.source = 'USER'
                    """, RecipeEntity.class)
                    .setParameter("id", recipeId).setParameter("owner", user).getSingleResultOrNull();
            case API -> favoriteRecipe(userId, recipeId);
        };
        if (recipe == null) {
            return Optional.empty();
        }

        var key = new SavedWeekEntity.Key(userId, date.with(DayOfWeek.MONDAY));
        if (entityManager.find(SavedWeekEntity.class, key) == null) {
            entityManager.persist(new SavedWeekEntity(key));
        }

        var model = recipeMapper.toModel(recipe);
        model.setId(recipeId);
        var meal = MealPlan.schedule(userId, model, date, type);
        var entry = new MealPlanEntity(meal, recipe);
        entityManager.persist(entry);
        return Optional.of(new MealPlan(entry.getId(), userId, model, date, type, meal.servings()));
    }

    private RecipeEntity favoriteRecipe(int userId, int recipeId) {
        var favorite = entityManager.find(FavoriteEntity.class, new FavoriteIdEntity(userId, recipeId));
        if (favorite == null) {
            return null;
        }

        String externalId = Integer.toString(recipeId);
        var existing = entityManager.createQuery("""
                select r from RecipeEntity r where r.source = 'API' and r.externalId = :id
                """, RecipeEntity.class).setParameter("id", externalId).getSingleResultOrNull();
        if (existing != null || favorite.getRecipeJson() == null) {
            return existing;
        }

        // Favorites store API JSON. The meal foreign key needs a local recipe ID.
        var dto = jsonMapper.readValue(favorite.getRecipeJson(), RecipeDto.class);
        if (dto == null || dto.getId() != recipeId || dto.getName() == null) {
            return null;
        }
        var recipe = recipeMapper.toEntity(recipeDtoMapper.toModel(dto));
        recipe.setId(0);
        recipe.setSource("API");
        recipe.setExternalId(externalId);
        recipe.setServings(Math.max(1, recipe.getServings()));
        if (recipe.getInstructions() == null) {
            recipe.setInstructions(List.of());
        }
        if (recipe.getIngredients() != null) {
            recipe.getIngredients().forEach(ingredient -> ingredient.setId(0));
        }
        entityManager.persist(recipe);
        return recipe;
    }

    @Override
    @Async
    @Transactional(readOnly = true)
    public CompletableFuture<List<SavedWeek>> findWeeks(int userId) {
        var cb = entityManager.getCriteriaBuilder();
        var query = cb.createQuery(SavedWeekEntity.class);
        var week = query.from(SavedWeekEntity.class);

        query.select(week)
                .where(cb.equal(week.get("id").get("userId"), userId))
                .orderBy(cb.desc(week.get("id").get("weekStart")));

        List<SavedWeekEntity> weeks = entityManager.createQuery(query).getResultList();
        if (weeks.isEmpty()) {
            return CompletableFuture.completedFuture(List.of());
        }

        Map<LocalDate, List<MealPlanEntity>> mealsByWeek = findMeals(userId).stream()
                .collect(Collectors.groupingBy(meal -> meal.getMealDate().with(DayOfWeek.MONDAY)));

        List<SavedWeek> result = weeks.stream()
                .map(savedWeek -> savedWeekMapper.toModel(savedWeek,
                        mealsByWeek.getOrDefault(savedWeek.getId().weekStart(), List.of())))
                .toList();

        return CompletableFuture.completedFuture(result);
    }

    private List<MealPlanEntity> findMeals(int userId) {
        var cb = entityManager.getCriteriaBuilder();
        var query = cb.createQuery(MealPlanEntity.class);
        var meal = query.from(MealPlanEntity.class);

        // Load ingredients separately in batches because several meals can share a recipe.
        meal.fetch("recipe", JoinType.INNER);

        query.select(meal)
                .where(cb.equal(meal.get("userId"), userId))
                .orderBy(cb.asc(meal.get("id")));

        return entityManager.createQuery(query).getResultList();
    }
}
