
package org.example.novyru.Application.Mappers;

import org.example.novyru.Application.DTOs.RecipeDto;
import org.example.novyru.Domain.Models.Recipe;

import org.example.novyru.Application.DTOs.CreateRecipeRequest;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import java.util.List;

@Mapper(
        componentModel = "spring",
        uses = {IngredientDtoMapper.class}
)
public interface RecipeDtoMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "imageUrl", ignore = true)
    @Mapping(target = "cookTime", ignore = true)
    Recipe fromCreateRequest(CreateRecipeRequest request);

    // DTO -> Domain Model
    Recipe toModel(RecipeDto dto);

    // Domain Model -> DTO
    RecipeDto toDto(Recipe model);

    // List conversions
    List<Recipe> toModels(List<RecipeDto> dtos);

    List<RecipeDto> toDtos(List<Recipe> models);
}
