package org.example.novyru.ServiceTests;

import org.example.novyru.Application.DTOs.RecipeDto;
import org.example.novyru.Application.DTOs.UserDTOs.AccountResponseDto;
import org.example.novyru.Application.DTOs.UserDTOs.UserResponseDto;
import org.example.novyru.Application.Mappers.RecipeDtoMapper;
import org.example.novyru.Application.Mappers.UserDtoMapper;
import org.example.novyru.Application.Services.AccountService;
import org.example.novyru.Domain.Interfaces.Repositories.IFavoriteRecipeRepository;
import org.example.novyru.Domain.Interfaces.Repositories.IRecipeRepository;
import org.example.novyru.Domain.Interfaces.Repositories.IUserRepository;
import org.example.novyru.Domain.Models.Recipe;
import org.example.novyru.Domain.Models.User;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AccountServiceTest {

    private final IUserRepository userRepository = mock(IUserRepository.class);
    private final IRecipeRepository recipeRepository = mock(IRecipeRepository.class);
    private final IFavoriteRecipeRepository favoriteRepository = mock(IFavoriteRecipeRepository.class);
    private final UserDtoMapper userDtoMapper = mock(UserDtoMapper.class);
    private final RecipeDtoMapper recipeDtoMapper = mock(RecipeDtoMapper.class);

    private final AccountService service = new AccountService(
            userRepository, recipeRepository, favoriteRepository,
            userDtoMapper, recipeDtoMapper);

    @Test
    void getAccount_WithRecipesAndFavorites_ShouldReturnAccount() {
        // Arrange
        int userId = 1;
        User user = new User(userId, "Alex", "alex@example.com", "unused-hash");
        UserResponseDto userDto = new UserResponseDto(userId, "Alex", "alex@example.com");

        Recipe soup = new Recipe();
        soup.setPrepTime(10);
        soup.setCookTime(20);

        Recipe pasta = new Recipe();
        pasta.setPrepTime(5);
        pasta.setCookTime(15);

        List<Recipe> recipes = List.of(soup, pasta);
        RecipeDto soupDto = new RecipeDto();
        soupDto.setName("Soup");
        RecipeDto pastaDto = new RecipeDto();
        pastaDto.setName("Pasta");
        List<RecipeDto> recipeDtos = List.of(soupDto, pastaDto);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(recipeRepository.findCreatedRecipesByUserId(userId)).thenReturn(recipes);
        when(favoriteRepository.findFavoriteRecipeIdsByUserId(userId))
                .thenReturn(List.of(42, 43, 44));
        when(userDtoMapper.toResponse(user)).thenReturn(userDto);
        when(recipeDtoMapper.toDtos(recipes)).thenReturn(recipeDtos);

        // Act
        AccountResponseDto result = service.getAccount(userId);

        // Assert
        assertEquals(userDto, result.user());
        assertEquals(recipeDtos, result.recipes());
        assertEquals(2, result.statistics().recipesCreated());
        assertEquals(3, result.statistics().recipesFavorited());
        assertEquals(50L, result.statistics().totalMinutes());
    }

    @Test
    void getAccount_WithoutRecipesOrFavorites_ShouldReturnZeroStatistics() {
        // Arrange
        int userId = 1;
        User user = new User(userId, "Alex", "alex@example.com", "unused-hash");
        UserResponseDto userDto = new UserResponseDto(userId, "Alex", "alex@example.com");

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(recipeRepository.findCreatedRecipesByUserId(userId)).thenReturn(List.of());
        when(favoriteRepository.findFavoriteRecipeIdsByUserId(userId)).thenReturn(List.of());
        when(userDtoMapper.toResponse(user)).thenReturn(userDto);
        when(recipeDtoMapper.toDtos(List.of())).thenReturn(List.of());

        // Act
        AccountResponseDto result = service.getAccount(userId);

        // Assert
        assertEquals(userDto, result.user());
        assertEquals(List.of(), result.recipes());
        assertEquals(0, result.statistics().recipesCreated());
        assertEquals(0, result.statistics().recipesFavorited());
        assertEquals(0L, result.statistics().totalMinutes());
    }

    @Test
    void getAccount_WithUnknownUser_ShouldThrowNotFound() {
        // Arrange
        int userId = 1;
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        // Act & Assert
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> service.getAccount(userId));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verifyNoInteractions(recipeRepository, favoriteRepository, userDtoMapper, recipeDtoMapper);
    }
}
