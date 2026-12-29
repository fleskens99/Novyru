package org.example.novyru.MapperTests;

import org.example.novyru.Domain.Models.MealPlan;
import org.example.novyru.Domain.Models.Recipe;
import org.example.novyru.Infrastructure.Entities.MealPlanEntity;
import org.example.novyru.Infrastructure.Entities.RecipeEntity;
import org.example.novyru.Infrastructure.Mappers.MealPlanMapper;
import org.example.novyru.Infrastructure.Mappers.RecipeMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringJUnitConfig(MealPlanMapperTest.TestConfig.class)
class MealPlanMapperTest {

    @Configuration
    @ComponentScan(
            basePackageClasses = MealPlanMapper.class,
            useDefaultFilters = false,
            includeFilters = @ComponentScan.Filter(
                    type = FilterType.ASSIGNABLE_TYPE,
                    classes = MealPlanMapper.class
            )
    )
    static class TestConfig {
    }

    @Autowired
    private MealPlanMapper mapper;

    @MockitoBean
    private RecipeMapper recipes;

    @Test
    void mapsMealFieldsAndRestoresApiIdWithoutChangingEntity() {
        // Arrange
        var entity = meal(17, "API", "801");
        var recipe = mappedRecipe(17);

        when(recipes.toModel(entity.getRecipe())).thenReturn(recipe);

        // Act
        var result = mapper.toModel(entity);

        // Assert
        assertEquals(17, result.id());
        assertEquals(42, result.userId());
        assertEquals(LocalDate.of(2026, 12, 21), result.mealDate());
        assertEquals(MealPlan.MealType.LUNCH, result.mealType());
        assertEquals(4, result.servings());
        assertSame(recipe, result.recipe());
        assertEquals(801, result.recipe().getId());
        assertEquals(17, entity.getRecipe().getId());

        verify(recipes).toModel(entity.getRecipe());
    }

    @Test
    void mapsListInOrderAndKeepsLocalRecipeId() {
        // Arrange
        var local = meal(9, "USER", null);
        var api = meal(5, "API", "501");

        when(recipes.toModel(local.getRecipe())).thenReturn(mappedRecipe(9));
        when(recipes.toModel(api.getRecipe())).thenReturn(mappedRecipe(5));

        // Act
        var meals = mapper.toModels(List.of(local, api));

        // Assert
        assertEquals(2, meals.size());
        assertEquals(List.of(9, 5), meals.stream().map(MealPlan::id).toList());
        assertEquals(9, meals.getFirst().recipe().getId());
        assertEquals(501, meals.getLast().recipe().getId());

        verify(recipes).toModel(local.getRecipe());
        verify(recipes).toModel(api.getRecipe());
    }

    @Test
    void emptyListDoesNotMapAnyRecipes() {
        // Act
        var result = mapper.toModels(List.of());

        // Assert
        assertTrue(result.isEmpty());
        verifyNoInteractions(recipes);
    }

    @Test
    void malformedApiIdThrowsNumberFormatException() {
        // Arrange
        var entity = meal(7, "API", "invalid");

        when(recipes.toModel(entity.getRecipe())).thenReturn(mappedRecipe(7));

        // Act & Assert
        assertThrows(NumberFormatException.class, () -> mapper.toModel(entity));
    }

    @Test
    void nullEntityReturnsNull() {
        assertNull(mapper.toModel(null));
        verifyNoInteractions(recipes);
    }

    @Test
    void nullListReturnsNull() {
        assertNull(mapper.toModels(null));
        verifyNoInteractions(recipes);
    }

    private MealPlanEntity meal(int id, String source, String externalId) {
        var recipe = new RecipeEntity();
        recipe.setId(id);
        recipe.setSource(source);
        recipe.setExternalId(externalId);

        var meal = mock(MealPlanEntity.class);

        when(meal.getId()).thenReturn(id);
        when(meal.getUserId()).thenReturn(42);
        when(meal.getMealDate()).thenReturn(LocalDate.of(2026, 12, 21));
        when(meal.getMealType()).thenReturn(MealPlan.MealType.LUNCH);
        when(meal.getServings()).thenReturn(4);
        when(meal.getRecipe()).thenReturn(recipe);

        return meal;
    }

    private Recipe mappedRecipe(int id) {
        var recipe = new Recipe();
        recipe.setId(id);
        return recipe;
    }
}