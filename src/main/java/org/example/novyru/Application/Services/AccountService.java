package org.example.novyru.Application.Services;

import lombok.RequiredArgsConstructor;
import org.example.novyru.Application.DTOs.UserDTOs.AccountResponseDto;
import org.example.novyru.Application.Mappers.AccountDtoMapper;
import org.example.novyru.Domain.Interfaces.Repositories.IFavoriteRecipeRepository;
import org.example.novyru.Domain.Interfaces.Repositories.IRecipeRepository;
import org.example.novyru.Domain.Interfaces.Repositories.IUserRepository;
import org.example.novyru.Domain.Models.Recipe;
import org.example.novyru.Domain.Models.User;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final IUserRepository userRepository;
    private final IRecipeRepository recipeRepository;
    private final IFavoriteRecipeRepository favoriteRepository;
    private final AccountDtoMapper accountDtoMapper;

    @Transactional(readOnly = true)
    public AccountResponseDto getAccount(int userId) {
        User user = getUser(userId);
        List<Recipe> recipes = getCreatedRecipes(userId);
        int favoriteCount = getFavoriteCount(userId);

        AccountResponseDto.Statistics statistics =
                calculateStatistics(recipes, favoriteCount);

        return accountDtoMapper.toResponse(user, statistics, recipes);
    }

    private User getUser(int userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found."
                ));
    }

    private List<Recipe> getCreatedRecipes(int userId) {
        return recipeRepository.findCreatedRecipesByUserId(userId);
    }

    private int getFavoriteCount(int userId) {
        return favoriteRepository
                .findFavoriteRecipeIdsByUserId(userId)
                .size();
    }

    private AccountResponseDto.Statistics calculateStatistics(
            List<Recipe> recipes, int favoriteCount) {

        return new AccountResponseDto.Statistics(
                recipes.size(),
                favoriteCount,
                calculateTotalMinutes(recipes)
        );
    }

    private long calculateTotalMinutes(List<Recipe> recipes) {
        return recipes.stream()
                .mapToLong(recipe ->
                        (long) recipe.getPrepTime() + recipe.getCookTime())
                .sum();
    }
}
