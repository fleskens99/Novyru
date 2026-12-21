package org.example.novyru.Application.DTOs.UserDTOs;

import org.example.novyru.Application.DTOs.RecipeDto;

import java.util.List;

public record AccountResponseDto(

        UserResponseDto user,

        Statistics statistics,

        List<RecipeDto> recipes

) {

    public record Statistics(

            int recipesCreated,

            int recipesFavorited,

            long totalMinutes

    ) {}
}