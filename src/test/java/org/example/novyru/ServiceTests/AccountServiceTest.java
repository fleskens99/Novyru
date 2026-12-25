package org.example.novyru.ServiceTests;

import org.example.novyru.Application.DTOs.RecipeDto;
import org.example.novyru.Application.DTOs.UserDTOs.AccountResponseDto;
import org.example.novyru.Application.DTOs.UserDTOs.UserResponseDto;
import org.example.novyru.Application.Mappers.AccountDtoMapper;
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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AccountServiceTest {

    private final IUserRepository userRepository =
            mock(IUserRepository.class);

    private final IRecipeRepository recipeRepository =
            mock(IRecipeRepository.class);

    private final IFavoriteRecipeRepository favoriteRepository =
            mock(IFavoriteRecipeRepository.class);

    private final AccountDtoMapper accountDtoMapper =
            mock(AccountDtoMapper.class);

    private final AccountService service = new AccountService(
            userRepository,
            recipeRepository,
            favoriteRepository,
            accountDtoMapper
    );

    @Test
    void getAccount_WithRecipesAndFavorites_ShouldReturnAccount() {

        // Arrange
        int userId = 1;

        User user = new User(
                userId, "Alex", "alex@example.com", "unused-hash"
        );

        UserResponseDto userDto = new UserResponseDto(
                userId, "Alex", "alex@example.com"
        );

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

        AccountResponseDto.Statistics statistics =
                new AccountResponseDto.Statistics(2, 3, 50L);

        AccountResponseDto expected =
                new AccountResponseDto(userDto, statistics, recipeDtos);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(recipeRepository.findCreatedRecipesByUserId(userId))
                .thenReturn(recipes);

        when(favoriteRepository.findFavoriteRecipeIdsByUserId(userId))
                .thenReturn(List.of(42, 43, 44));

        when(accountDtoMapper.toResponse(user, statistics, recipes))
                .thenReturn(expected);

        // Act
        AccountResponseDto result = service.getAccount(userId);

        // Assert
        assertSame(expected, result);

        verify(accountDtoMapper)
                .toResponse(user, statistics, recipes);
    }

    @Test
    void getAccount_WithoutRecipesOrFavorites_ShouldReturnZeroStatistics() {

        // Arrange
        int userId = 1;

        User user = new User(
                userId, "Alex", "alex@example.com", "unused-hash"
        );

        UserResponseDto userDto = new UserResponseDto(
                userId, "Alex", "alex@example.com"
        );

        List<Recipe> recipes = List.of();

        AccountResponseDto.Statistics statistics =
                new AccountResponseDto.Statistics(0, 0, 0L);

        AccountResponseDto expected =
                new AccountResponseDto(userDto, statistics, List.of());

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(recipeRepository.findCreatedRecipesByUserId(userId))
                .thenReturn(recipes);

        when(favoriteRepository.findFavoriteRecipeIdsByUserId(userId))
                .thenReturn(List.of());

        when(accountDtoMapper.toResponse(user, statistics, recipes))
                .thenReturn(expected);

        // Act
        AccountResponseDto result = service.getAccount(userId);

        // Assert
        assertSame(expected, result);

        verify(accountDtoMapper)
                .toResponse(user, statistics, recipes);
    }

    @Test
    void getAccount_WithUnknownUser_ShouldThrowNotFound() {

        // Arrange
        int userId = 1;

        when(userRepository.findById(userId))
                .thenReturn(Optional.empty());

        // Act & Assert
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.getAccount(userId)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verifyNoInteractions(
                recipeRepository,
                favoriteRepository,
                accountDtoMapper
        );
    }
}