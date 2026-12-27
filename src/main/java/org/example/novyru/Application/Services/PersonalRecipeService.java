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
        validateUser(userId);
        validateQuantities(request);

        var recipe = mapper.fromCreateRequest(request);
        try {
            return repository.createPersonal(userId, recipe).orElseThrow(this::loginRequired);
        } catch (DataAccessException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Could not save the recipe.", e);
        }
    }

    public void update(Integer userId, int recipeId, CreateRecipeRequest request) {
        validateUser(userId);
        validateRecipeId(recipeId);
        validateQuantities(request);

        var recipe = mapper.fromCreateRequest(request);
        try {
            if (!repository.updatePersonal(userId, recipeId, recipe)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Recipe not found.");
            }
        } catch (DataAccessException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Could not update the recipe.", e);
        }
    }

    public void delete(Integer userId, int recipeId) {
        validateUser(userId);
        validateRecipeId(recipeId);

        try {
            if (!repository.deletePersonal(userId, recipeId)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Recipe not found.");
            }
        } catch (DataAccessException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Could not delete the recipe.", e);
        }
    }

    private void validateUser(Integer userId) {
        if (userId == null || userId <= 0) {
            throw loginRequired();
        }
    }

    private void validateRecipeId(int recipeId) {
        if (recipeId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid recipe ID.");
        }
    }

    private void validateQuantities(CreateRecipeRequest request) {
        if (request.ingredients().stream().anyMatch(i -> !Double.isFinite(i.quantity()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid ingredient quantity.");
        }
    }

    private ResponseStatusException loginRequired() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please log in.");
    }
}
