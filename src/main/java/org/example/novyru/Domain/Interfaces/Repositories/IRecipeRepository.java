package org.example.novyru.Domain.Interfaces.Repositories;

import org.example.novyru.Domain.Models.Recipe;

import java.util.List;
import java.util.OptionalInt;

public interface IRecipeRepository {

    // Empty when the session user no longer exists.
    OptionalInt createPersonal(int userId, Recipe recipe);

    boolean updatePersonal(int userId, int recipeId, Recipe changes);

    boolean deletePersonal(int userId, int recipeId);

    List<Recipe> findCreatedRecipesByUserId(int userId);

}