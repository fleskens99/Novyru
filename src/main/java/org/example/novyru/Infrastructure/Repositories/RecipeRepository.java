package org.example.novyru.Infrastructure.Repositories;

import org.example.novyru.Domain.Interfaces.Repositories.IRecipeRepository;
import org.example.novyru.Domain.Models.Recipe;
import org.example.novyru.Infrastructure.Entities.RecipeEntity;
import org.example.novyru.Infrastructure.Mappers.RecipeMapper;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.JoinType;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public class RecipeRepository implements IRecipeRepository {

    @PersistenceContext
    private EntityManager entityManager;

    private final RecipeMapper recipeMapper;

    public RecipeRepository(RecipeMapper recipeMapper) {
        this.recipeMapper = recipeMapper;
    }

    // FIND CREATED RECIPES BY USER ID

    @Override
    @Transactional(readOnly = true)
    public List<Recipe> findCreatedRecipesByUserId(int userId) {

        CriteriaBuilder cb =
                entityManager.getCriteriaBuilder();

        CriteriaQuery<RecipeEntity> query =
                cb.createQuery(RecipeEntity.class);

        Root<RecipeEntity> recipe =
                query.from(RecipeEntity.class);

        recipe.fetch("ingredients", JoinType.LEFT);

        query.select(recipe)
                .distinct(true)
                .where(
                        cb.equal(
                                recipe.get("createdBy").get("id"),
                                (long) userId
                        ),
                        cb.equal(
                                recipe.get("source"),
                                "USER"
                        )
                )
                .orderBy(
                        cb.asc(recipe.get("id"))
                );

        return entityManager.createQuery(query)
                .getResultList()
                .stream()
                .map(recipeMapper::toModel)
                .toList();
    }
}