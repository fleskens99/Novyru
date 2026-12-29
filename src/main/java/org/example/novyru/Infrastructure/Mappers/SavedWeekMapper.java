package org.example.novyru.Infrastructure.Mappers;

import org.example.novyru.Domain.Models.SavedWeek;
import org.example.novyru.Infrastructure.Entities.MealPlanEntity;
import org.example.novyru.Infrastructure.Entities.SavedWeekEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring", uses = MealPlanMapper.class)
public interface SavedWeekMapper {

    // Entity -> Domain
    @Mapping(target = "userId", source = "week.id.userId")
    @Mapping(target = "weekStart", source = "week.id.weekStart")
    @Mapping(target = "meals", source = "meals")
    SavedWeek toModel(SavedWeekEntity week, List<MealPlanEntity> meals);
}