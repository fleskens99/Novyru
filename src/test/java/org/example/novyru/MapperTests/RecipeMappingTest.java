package org.example.novyru.MapperTests;

import org.example.novyru.Application.DTOs.*;
import org.example.novyru.Application.Mappers.*;
import org.example.novyru.Domain.Models.*;
import org.example.novyru.Infrastructure.Entities.*;
import org.example.novyru.Infrastructure.Mappers.*;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

@SpringJUnitConfig({RecipeDtoMapperImpl.class, IngredientDtoMapperImpl.class})
class RecipeMappingTest {
    @Autowired private RecipeDtoMapper recipeDtoMapper;
    @Autowired private IngredientDtoMapper ingredientDtoMapper;
    private final RecipeMapper recipeMapper = Mappers.getMapper(RecipeMapper.class);
    private final IngredientMapper ingredientMapper = Mappers.getMapper(IngredientMapper.class);

    private Ingredient ingredient() {
        Ingredient i = new Ingredient();
        i.setId(7);
        i.setName("Tomato");
        i.setCategory("Vegetable");
        i.setQuantity(2.5);
        i.setUnit("kg");
        return i;
    }
    private Recipe recipe() {
        Recipe r = new Recipe();
        r.setId(42);
        r.setName("Tomato soup");
        r.setDescription("A simple soup");
        r.setDifficulty("Easy");
        r.setInstructions(List.of("Chop", "Cook"));
        r.setIngredients(List.of(ingredient()));
        return r;
    }
    @Test
    void recipeDtoRoundTripPreservesAllDomainFields() {
        Recipe original = recipe();
        RecipeDto dto = recipeDtoMapper.toDto(original);
        assertAll(
                () -> assertEquals(42, dto.getId()),
                () -> assertEquals("Tomato soup", dto.getName()),
                () -> assertEquals("A simple soup", dto.getDescription()),
                () -> assertEquals("Easy", dto.getDifficulty()),
                () -> assertEquals(List.of("Chop", "Cook"), dto.getInstructions()),
                () -> assertEquals("Tomato", dto.getIngredients().get(0).getName()),
                () -> assertEquals(2.5, dto.getIngredients().get(0).getQuantity()),
                () -> assertEquals(original, recipeDtoMapper.toModel(dto))
        );
        assertEquals(List.of(original), recipeDtoMapper.toModels(recipeDtoMapper.toDtos(List.of(original))));
    }
    @Test
    void recipeEntityRoundTripPreservesAllDomainFields() {
        Recipe original = recipe();
        RecipeEntity entity = recipeMapper.toEntity(original);
        assertEquals(42, entity.getId());
        assertEquals("Tomato soup", entity.getName());
        assertEquals("Tomato", entity.getIngredients().get(0).getName());
        assertEquals(List.of("Chop", "Cook"), entity.getInstructions());
        assertEquals(original, recipeMapper.toModel(entity));
    }
    @Test
    void ingredientMappingsPreserveFieldsAndLists() {
        Ingredient original = ingredient();
        IngredientDto dto = ingredientDtoMapper.toDto(original);
        IngredientEntity entity = ingredientMapper.toEntity(original);
        assertEquals(7, dto.getId());
        assertEquals("Vegetable", dto.getCategory());
        assertEquals("kg", entity.getUnit());
        assertEquals(original, ingredientDtoMapper.toModel(dto));
        assertEquals(original, ingredientMapper.toModel(entity));
        assertEquals(List.of(original), ingredientDtoMapper.toModels(ingredientDtoMapper.toDtos(List.of(original))));
        assertEquals(List.of(original), ingredientMapper.toModels(ingredientMapper.toEntities(List.of(original))));
    }
    @Test
    void nullObjectsAndListsRemainNull() {
        assertNull(recipeDtoMapper.toModel(null));
        assertNull(recipeDtoMapper.toDto(null));
        assertNull(recipeDtoMapper.toModels(null));
        assertNull(recipeDtoMapper.toDtos(null));
        assertNull(recipeMapper.toModel(null));
        assertNull(recipeMapper.toEntity(null));
        assertNull(ingredientDtoMapper.toModel(null));
        assertNull(ingredientDtoMapper.toDto(null));
        assertNull(ingredientDtoMapper.toModels(null));
        assertNull(ingredientDtoMapper.toDtos(null));
        assertNull(ingredientMapper.toModel(null));
        assertNull(ingredientMapper.toEntity(null));
        assertNull(ingredientMapper.toModels(null));
        assertNull(ingredientMapper.toEntities(null));
    }
    @Test
    void emptyCollectionsRemainEmpty() {
        assertTrue(recipeDtoMapper.toDtos(List.of()).isEmpty());
        assertTrue(recipeDtoMapper.toModels(List.of()).isEmpty());
        assertTrue(ingredientDtoMapper.toDtos(List.of()).isEmpty());
        assertTrue(ingredientDtoMapper.toModels(List.of()).isEmpty());
        assertTrue(ingredientMapper.toEntities(List.of()).isEmpty());
        assertTrue(ingredientMapper.toModels(List.of()).isEmpty());
        Recipe r = recipe();
        r.setIngredients(List.of());
        r.setInstructions(List.of());
        assertEquals(r, recipeMapper.toModel(recipeMapper.toEntity(r)));
        assertEquals(r, recipeDtoMapper.toModel(recipeDtoMapper.toDto(r)));
    }
    @Test
    void recipesWithoutNestedDataRemainNull() {
        Recipe r = new Recipe();
        assertNull(recipeMapper.toEntity(r).getIngredients());
        assertNull(recipeMapper.toEntity(r).getInstructions());
        assertNull(recipeDtoMapper.toDto(r).getIngredients());
        assertNull(recipeDtoMapper.toDto(r).getInstructions());
        assertEquals(r, recipeMapper.toModel(recipeMapper.toEntity(r)));
        assertEquals(r, recipeDtoMapper.toModel(recipeDtoMapper.toDto(r)));
    }

    @Test
    void mapsEditableFieldsAndNestedIngredients() {
        var ingredient = new CreateRecipeRequest.IngredientInput("Tomato", "Produce", "kg", 2.5);
        var input = new CreateRecipeRequest("Soup", "Lunch", "Easy",
                List.of(ingredient), List.of("Blend"), "Dinner", 12, 4);

        Recipe mapped = recipeDtoMapper.fromCreateRequest(input);

        assertEquals("Dinner", mapped.getMealType());
        assertEquals(12, mapped.getPrepTime());
        assertEquals(4, mapped.getServings());
        assertEquals("Produce", mapped.getIngredients().getFirst().getCategory());
        assertEquals(0, mapped.getId());
    }

    @Test
    void fiveFieldCreateRequestStillDefaultsToOneServingAndZeroMinutes() {
        var ingredient = new CreateRecipeRequest.IngredientInput("Egg", null, null, 1.0);
        var input = new CreateRecipeRequest("Egg", null, "Easy", List.of(ingredient), List.of("Boil"));

        Recipe mapped = recipeDtoMapper.fromCreateRequest(input);

        assertEquals(1, mapped.getServings());
        assertEquals(0, mapped.getPrepTime());
    }

}
