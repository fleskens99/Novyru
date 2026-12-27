package org.example.novyru.MapperTests;

import org.example.novyru.Application.DTOs.UserDTOs.AccountResponseDto;
import org.example.novyru.Application.Mappers.AccountDtoMapper;
import org.example.novyru.Application.Mappers.AccountDtoMapperImpl;
import org.example.novyru.Application.Mappers.IngredientDtoMapperImpl;
import org.example.novyru.Application.Mappers.RecipeDtoMapperImpl;
import org.example.novyru.Application.Mappers.UserDtoMapperImpl;
import org.example.novyru.Domain.Models.Recipe;
import org.example.novyru.Domain.Models.User;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringJUnitConfig({
        AccountDtoMapperImpl.class,
        UserDtoMapperImpl.class,
        RecipeDtoMapperImpl.class,
        IngredientDtoMapperImpl.class
})
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class AccountMapperTest {

    @Autowired
    private AccountDtoMapper mapper;

    private final User user = new User(7, "Alex", "alex@example.test", "test-hash");
    private final AccountResponseDto.Statistics statistics =
            new AccountResponseDto.Statistics(1, 3, 25L);

    @Test
    @Order(1)
    void mapsUserStatisticsAndRecipesToAccountResponse() {
        // Arrange
        Recipe recipe = new Recipe();
        recipe.setId(42);
        recipe.setName("Tomato soup");

        // Act
        var response = mapper.toResponse(user, statistics, List.of(recipe));

        // Assert
        assertNotNull(response);
        assertEquals(user.getId(), response.user().getId().intValue());
        assertEquals(user.getName(), response.user().getName());
        assertEquals(user.getEmail(), response.user().getEmail());
        assertEquals(statistics, response.statistics());
        assertEquals(1, response.recipes().size());
        assertEquals(42, response.recipes().getFirst().getId());
        assertEquals("Tomato soup", response.recipes().getFirst().getName());
    }

    @Test
    @Order(2)
    void keepsEmptyRecipeListForUserWithoutRecipes() {
        var emptyStats = new AccountResponseDto.Statistics(0, 3, 0L);

        var response = mapper.toResponse(user, emptyStats, List.of());

        assertEquals(emptyStats, response.statistics());
        assertTrue(response.recipes().isEmpty());
    }

    @Test
    @Order(3)
    void mapsUserWhenStatisticsAndRecipesAreNull() {
        var response = mapper.toResponse(user, null, null);

        assertEquals(user.getEmail(), response.user().getEmail());
        assertNull(response.statistics());
        assertNull(response.recipes());
    }

    @Test
    @Order(4)
    void mapsStatisticsWhenUserAndRecipesAreNull() {
        var response = mapper.toResponse(null, statistics, null);

        assertNull(response.user());
        assertEquals(statistics, response.statistics());
        assertNull(response.recipes());
    }

    @Test
    @Order(5)
    void mapsRecipesWhenUserAndStatisticsAreNull() {
        Recipe recipe = new Recipe();
        recipe.setName("Pasta");

        var response = mapper.toResponse(null, null, List.of(recipe));

        assertNull(response.user());
        assertNull(response.statistics());
        assertEquals("Pasta", response.recipes().getFirst().getName());
    }

    @Test
    @Order(6)
    void returnsNullWhenAllInputsAreNull() {
        assertNull(mapper.toResponse(null, null, null));
    }
}
