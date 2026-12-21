package org.example.novyru.Application.Services;

import lombok.RequiredArgsConstructor;

import org.example.novyru.Application.DTOs.UserDTOs.AccountResponseDto;

import org.example.novyru.Application.Mappers.RecipeDtoMapper;
import org.example.novyru.Application.Mappers.UserDtoMapper;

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

    private final UserDtoMapper userDtoMapper;

    private final RecipeDtoMapper recipeDtoMapper;

    @Transactional(readOnly = true)
    public AccountResponseDto getAccount(int userId) {

        // Retrieve user information

        User user = userRepository.findById(userId)

                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found."
                ));

        // Retrieve recipes created by the user

        List<Recipe> recipes =
                recipeRepository.findCreatedRecipesByUserId(
                        userId
                );

        // Calculate the number of created recipes

        int recipesCreated = recipes.size();

        // Calculate the number of favorited recipes

        int recipesFavorited = favoriteRepository

                .findFavoriteRecipeIdsByUserId(userId)
                .size();

        // Calculate total preparation and cooking minutes

        long totalMinutes = recipes.stream()

                .mapToLong(recipe ->
                        (long) recipe.getPrepTime()
                                + recipe.getCookTime()
                )

                .sum();

        // Create the statistics response

        AccountResponseDto.Statistics statistics =
                new AccountResponseDto.Statistics(
                        recipesCreated,
                        recipesFavorited,
                        totalMinutes
                );

        // Return the complete account information

        return new AccountResponseDto(

                userDtoMapper.toResponse(user),

                statistics,

                recipeDtoMapper.toDtos(recipes)
        );
    }
}