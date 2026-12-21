package org.example.novyru.Domain.Interfaces.Repositories;

import org.example.novyru.Domain.Models.Recipe;

import java.util.List;

public interface IRecipeRepository {

    List<Recipe> findCreatedRecipesByUserId(int userId);

}