package org.example.novyru.Application.Mappers;

import org.example.novyru.Application.DTOs.UserDTOs.AccountResponseDto;

import org.example.novyru.Domain.Models.User;
import org.example.novyru.Domain.Models.Recipe;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(
        componentModel = "spring",
        uses = {
                UserDtoMapper.class,
                RecipeDtoMapper.class
        }
)
public interface AccountDtoMapper {

    @Mapping(target = "user", source = "user")
    @Mapping(target = "statistics", source = "statistics")
    @Mapping(target = "recipes", source = "recipes")
    AccountResponseDto toResponse(
            User user,
            AccountResponseDto.Statistics statistics,
            List<Recipe> recipes
    );
}