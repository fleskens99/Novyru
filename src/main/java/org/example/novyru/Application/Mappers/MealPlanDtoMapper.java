package org.example.novyru.Application.Mappers;

import org.example.novyru.Application.DTOs.MealPlanDto;
import org.example.novyru.Domain.Models.MealPlan;
import org.example.novyru.Domain.Models.SavedWeek;
import org.mapstruct.*;

import java.util.List;

@Mapper(componentModel = "spring", uses = RecipeDtoMapper.class)
public interface MealPlanDtoMapper {

    // SavedWeek -> DTO
    @Mapping(target = "start", source = "weekStart")
    @Mapping(target = "name", source = "folderName")
    @Mapping(target = "entries", source = "meals")
    MealPlanDto toDto(SavedWeek week);

    // MealPlan -> Entry
    @Mapping(target = "day", source = "mealDate.dayOfWeek")
    @Mapping(target = "meal", source = "mealType")
    MealPlanDto.Entry toEntry(MealPlan meal);

    // Lists
    List<MealPlanDto> toDtos(List<SavedWeek> weeks);

    // Use planned servings
    @AfterMapping
    default void setServings(MealPlan meal, @MappingTarget MealPlanDto.Entry entry) {
        entry.recipe().setServings(meal.servings());
    }
}