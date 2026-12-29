package org.example.novyru.MapperTests;

import org.example.novyru.Domain.Models.MealPlan;
import org.example.novyru.Domain.Models.Recipe;
import org.example.novyru.Infrastructure.Entities.MealPlanEntity;
import org.example.novyru.Infrastructure.Entities.SavedWeekEntity;
import org.example.novyru.Infrastructure.Mappers.MealPlanMapper;
import org.example.novyru.Infrastructure.Mappers.SavedWeekMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringJUnitConfig(SavedWeekMapperTest.TestConfig.class)
class SavedWeekMapperTest {

    @Configuration
    @ComponentScan(
            basePackageClasses = SavedWeekMapper.class,
            useDefaultFilters = false,
            includeFilters = @ComponentScan.Filter(
                    type = FilterType.ASSIGNABLE_TYPE,
                    classes = SavedWeekMapper.class
            )
    )
    static class TestConfig {
    }

    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 21);
    private static final Instant SAVED_AT = Instant.parse("2026-12-19T13:00:00Z");

    @Autowired
    private SavedWeekMapper mapper;

    @MockitoBean
    private MealPlanMapper mealPlanMapper;

    @Test
    void mapsCompositeKeyMetadataAndMeals() {
        // Arrange
        var entity = week("Home");
        var mealEntities = List.of(mock(MealPlanEntity.class));

        var meal = new MealPlan(
                14, 42, new Recipe(), MONDAY, MealPlan.MealType.DINNER, 3);

        when(mealPlanMapper.toModels(mealEntities)).thenReturn(List.of(meal));

        // Act
        var result = mapper.toModel(entity, mealEntities);

        // Assert
        assertEquals(42, result.userId());
        assertEquals(MONDAY, result.weekStart());
        assertEquals("Home", result.folderName());
        assertEquals(SAVED_AT, result.savedAt());
        assertEquals(List.of(meal), result.meals());

        verify(mealPlanMapper).toModels(mealEntities);
    }

    @Test
    void mapsWeekWithoutMeals() {
        // Arrange
        var entity = week("Empty week");

        when(mealPlanMapper.toModels(List.of())).thenReturn(List.of());

        // Act
        var result = mapper.toModel(entity, List.of());

        // Assert
        assertEquals(42, result.userId());
        assertEquals(MONDAY, result.weekStart());
        assertEquals("Empty week", result.folderName());
        assertEquals(SAVED_AT, result.savedAt());
        assertTrue(result.meals().isEmpty());

        verify(mealPlanMapper).toModels(List.of());
    }

    @Test
    void mapsWeekWithNullFolderName() {
        // Arrange
        var entity = week(null);

        when(mealPlanMapper.toModels(List.of())).thenReturn(List.of());

        // Act
        var result = mapper.toModel(entity, List.of());

        // Assert
        assertNull(result.folderName());
        assertEquals(42, result.userId());
        assertEquals(MONDAY, result.weekStart());
        assertEquals(SAVED_AT, result.savedAt());
        assertTrue(result.meals().isEmpty());
    }

    @Test
    void mapsMultipleMealsInCorrectOrder() {
        // Arrange
        var entity = week("Weekly plan");

        var mealEntities = List.of(
                mock(MealPlanEntity.class),
                mock(MealPlanEntity.class)
        );

        var breakfast = new MealPlan(
                1, 42, new Recipe(), MONDAY, MealPlan.MealType.BREAKFAST, 2);

        var dinner = new MealPlan(
                2, 42, new Recipe(), MONDAY, MealPlan.MealType.DINNER, 4);

        when(mealPlanMapper.toModels(mealEntities))
                .thenReturn(List.of(breakfast, dinner));

        // Act
        var result = mapper.toModel(entity, mealEntities);

        // Assert
        assertEquals(2, result.meals().size());
        assertEquals(breakfast, result.meals().getFirst());
        assertEquals(dinner, result.meals().getLast());

        verify(mealPlanMapper).toModels(mealEntities);
    }

    @Test
    void returnsNullWhenBothInputsAreNull() {
        // Act
        var result = mapper.toModel(null, null);

        // Assert
        assertNull(result);
        verifyNoInteractions(mealPlanMapper);
    }

    private SavedWeekEntity week(String folderName) {
        var entity = mock(SavedWeekEntity.class);

        when(entity.getId()).thenReturn(new SavedWeekEntity.Key(42, MONDAY));
        when(entity.getFolderName()).thenReturn(folderName);
        when(entity.getSavedAt()).thenReturn(SAVED_AT);

        return entity;
    }
}