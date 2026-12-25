package org.example.novyru.Application.Services;

import org.example.novyru.Application.DTOs.RecipeDto;
import org.example.novyru.Application.DTOs.RecipeResponseDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ExternalRecipeService {

    private final RestClient restClient;

    @Autowired
    public ExternalRecipeService(@Value("${external.api.key}") String apiKey) {
        this(apiKey, RestClient.builder());
    }

    public ExternalRecipeService(String apiKey, RestClient.Builder builder) {
        this.restClient = builder
                .baseUrl("https://recipeapi.io/api/v1")
                .defaultHeader("Authorization", "Bearer " + apiKey)
                .build();
    }

    public List<RecipeDto> getRecipes() {
        RecipeResponseDto response = restClient.get()
                .uri("/recipes?lang=en")
                .retrieve()
                .body(RecipeResponseDto.class);

        if (response == null || response.getData() == null) {
            return List.of();
        }

        return response.getData();
    }

    public Map<String, Object> getRecipeById(int recipeId) {
        if (recipeId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid recipe ID: " + recipeId);
        }

        Map<?, ?> response;

        try {
            response = restClient.get()
                    .uri("/recipes/{id}?lang=en", recipeId)
                    .retrieve()
                    .body(Map.class);
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() == 404) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Recipe not found in external API.", e);
            }

            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Could not retrieve the recipe from the external API.", e);
        }

        if (response == null || !(response.get("data") instanceof Map<?, ?> data)) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "The external API returned invalid recipe data.");
        }

        Map<String, Object> recipe = new LinkedHashMap<>();
        data.forEach((key, value) -> {
            if (key instanceof String name) {
                recipe.put(name, value);
            }
        });

        if (!(recipe.get("id") instanceof Number number)
                || new BigDecimal(number.toString()).compareTo(BigDecimal.valueOf(recipeId)) != 0) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "The external API returned a mismatched recipe.");
        }

        return recipe;
    }

    public RecipeResponseDto getRecipesPage(int page, int perPage) {
        RecipeResponseDto response = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/recipes")
                        .queryParam("lang", "en")
                        .queryParam("page", page)
                        .queryParam("per_page", perPage)
                        .build())
                .retrieve()
                .body(RecipeResponseDto.class);

        if (response == null || response.getData() == null || response.getMeta() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Invalid paginated recipe response from external API.");
        }

        return response;
    }
}
