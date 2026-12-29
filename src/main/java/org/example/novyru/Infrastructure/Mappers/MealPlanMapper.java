package org.example.novyru.Infrastructure.Mappers;

import org.example.novyru.Domain.Models.MealPlan;
import org.example.novyru.Infrastructure.Entities.MealPlanEntity;
import org.mapstruct.*;

import java.util.List;

@Mapper(componentModel = "spring", uses = RecipeMapper.class)
public interface MealPlanMapper {

    // Entity -> Domain
    MealPlan toModel(MealPlanEntity entity);

    // Lists
    List<MealPlan> toModels(List<MealPlanEntity> entities);

    @AfterMapping
    default void setRecipeId(MealPlanEntity entity, @MappingTarget MealPlan model) {
        var recipe = entity.getRecipe();

        if ("API".equals(recipe.getSource())) {
            model.recipe().setId(Integer.parseInt(recipe.getExternalId()));
        }
    }
}