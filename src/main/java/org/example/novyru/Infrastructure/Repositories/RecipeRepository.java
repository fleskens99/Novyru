package org.example.novyru.Infrastructure.Repositories;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.LockModeType;
import jakarta.persistence.criteria.JoinType;
import lombok.RequiredArgsConstructor;
import org.example.novyru.Domain.Interfaces.Repositories.IRecipeRepository;
import org.example.novyru.Domain.Models.Recipe;
import org.example.novyru.Infrastructure.Entities.RecipeEntity;
import org.example.novyru.Infrastructure.Entities.UserEntity;
import org.example.novyru.Infrastructure.Mappers.RecipeMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.OptionalInt;

@Repository
@RequiredArgsConstructor
public class RecipeRepository implements IRecipeRepository {

    @PersistenceContext
    private EntityManager entityManager;

    private final RecipeMapper recipeMapper;

    @Override
    @Transactional
    public OptionalInt createPersonal(int userId, Recipe recipe) {
        UserEntity owner = entityManager.find(UserEntity.class, (long) userId);
        if (owner == null) {
            return OptionalInt.empty();
        }

        RecipeEntity entity = recipeMapper.toEntity(recipe);
        entity.setCreatedBy(owner);
        entity.setSource("USER");
        entityManager.persist(entity);
        return OptionalInt.of(entity.getId());
    }

    @Override
    @Transactional
    public boolean updatePersonal(int userId, int recipeId, Recipe changes) {
        var cb = entityManager.getCriteriaBuilder();
        var query = cb.createQuery(RecipeEntity.class);
        var recipe = query.from(RecipeEntity.class);

        query.select(recipe).where(
                cb.equal(recipe.get("id"), recipeId),
                cb.equal(recipe.get("createdBy").get("id"), (long) userId),
                cb.equal(recipe.get("source"), "USER")
        );

        RecipeEntity saved = entityManager.createQuery(query)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getSingleResultOrNull();
        if (saved == null) {
            return false;
        }

        // Update the managed recipe without changing its ID, owner or source.
        saved.setName(changes.getName());
        saved.setDescription(changes.getDescription());
        saved.setDifficulty(changes.getDifficulty());
        saved.setMealType(changes.getMealType());
        saved.setPrepTime(changes.getPrepTime());
        saved.setServings(changes.getServings());
        saved.setInstructions(changes.getInstructions());

        // Keep Hibernate's collection so orphan removal deletes the previous rows.
        var ingredients = saved.getIngredients();
        ingredients.clear();
        ingredients.addAll(recipeMapper.toEntity(changes).getIngredients());
        return true;
    }

    @Override
    @Transactional
    public boolean deletePersonal(int userId, int recipeId) {

        var cb = entityManager.getCriteriaBuilder();
        var query = cb.createCriteriaDelete(RecipeEntity.class);
        var recipe = query.from(RecipeEntity.class);

        query.where(
                cb.equal(recipe.get("id"), recipeId),
                cb.equal(recipe.get("createdBy").get("id"), (long) userId),
                cb.equal(recipe.get("source"), "USER")
        );

        return entityManager.createQuery(query).executeUpdate() == 1;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Recipe> findCreatedRecipesByUserId(int userId) {
        var cb = entityManager.getCriteriaBuilder();
        var query = cb.createQuery(RecipeEntity.class);
        var recipe = query.from(RecipeEntity.class);

        recipe.fetch("ingredients", JoinType.LEFT);

        query.select(recipe)
                .distinct(true)
                .where(
                        cb.equal(recipe.get("createdBy").get("id"), (long) userId),
                        cb.equal(recipe.get("source"), "USER")
                )
                .orderBy(cb.asc(recipe.get("id")));

        return entityManager.createQuery(query)
                .getResultList()
                .stream()
                .map(recipeMapper::toModel)
                .toList();
    }
}
