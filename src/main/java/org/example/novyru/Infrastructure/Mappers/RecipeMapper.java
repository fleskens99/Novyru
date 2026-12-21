package org.example.novyru.Infrastructure.Mappers;

import org.example.novyru.Domain.Models.Recipe;
import org.example.novyru.Infrastructure.Entities.RecipeEntity;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(
        componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface RecipeMapper {

    Recipe toModel(RecipeEntity entity);

    @Mapping(target = "source", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "externalId", ignore = true)
    RecipeEntity toEntity(Recipe model);
}