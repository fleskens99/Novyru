package org.example.novyru.Application.Services;

import org.example.novyru.Application.DTOs.CreateRecipeRequest;
import org.example.novyru.Application.Mappers.RecipeDtoMapper;
import org.example.novyru.Domain.Interfaces.Repositories.IRecipeRepository;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PersonalRecipeService {

    private final IRecipeRepository repository;
    private final RecipeDtoMapper mapper;

    public PersonalRecipeService(IRecipeRepository repository, RecipeDtoMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public int create(Integer userId, CreateRecipeRequest request) {
        if (userId == null || userId <= 0) {
            throw loginRequired();
        }
        if (request.ingredients().stream().anyMatch(i -> !Double.isFinite(i.quantity()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid ingredient quantity.");
        }

        var recipe = mapper.fromCreateRequest(request);
        try {
            return repository.createPersonal(userId, recipe).orElseThrow(this::loginRequired);
        } catch (DataAccessException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Could not save the recipe.", e);
        }
    }

    public void delete(Integer userId, int recipeId) {
        if (userId == null || userId <= 0) {
            throw loginRequired();
        }
        if (recipeId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid recipe ID.");
        }

        try {
            if (!repository.deletePersonal(userId, recipeId)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Recipe not found.");
            }
        } catch (DataAccessException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Could not delete the recipe.", e);
        }
    }

    private ResponseStatusException loginRequired() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please log in.");
    }
}
