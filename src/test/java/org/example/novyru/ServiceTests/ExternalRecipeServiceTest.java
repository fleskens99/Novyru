package org.example.novyru.ServiceTests;

import org.example.novyru.Application.DTOs.RecipeDto;
import org.example.novyru.Application.Services.ExternalRecipeService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseCreator;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ExternalRecipeServiceTest {

    private MockRestServiceServer server;
    private ExternalRecipeService service;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        service = new ExternalRecipeService("test-key", builder);
    }

    @AfterEach
    void verifyRequests() {
        server.verify();
    }

    @Test
    void parsesRecipeList() {
        expectGet("/recipes?lang=en", json("""
                {"data":[{"id":42,"name":"Tomato soup","meal_type":"Lunch"}]}
                """));

        List<RecipeDto> recipes = service.getRecipes();

        assertEquals(1, recipes.size());
        assertEquals(42, recipes.getFirst().getId());
        assertEquals("Tomato soup", recipes.getFirst().getName());
        assertEquals("Lunch", recipes.getFirst().getMealType());
    }

    @Test
    void returnsEmptyListWhenResponseHasNoBody() {
        expectGet("/recipes?lang=en", withNoContent());

        assertEquals(List.of(), service.getRecipes());
    }

    @Test
    void returnsEmptyListWhenResponseHasNoData() {
        expectGet("/recipes?lang=en", json("{}"));

        assertEquals(List.of(), service.getRecipes());
    }

    @Test
    void returnsRecipeDetailsIncludingNestedData() {
        expectGet("/recipes/42?lang=en", json("""
                {"data":{"id":42,"name":"Tomato soup","ingredients":[{"name":"Tomato"}]}}
                """));

        assertEquals(Map.of(
                "id", 42,
                "name", "Tomato soup",
                "ingredients", List.of(Map.of("name", "Tomato"))
        ), service.getRecipeById(42));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void rejectsNonPositiveRecipeIdBeforeCallingProvider(int recipeId) {
        ResponseStatusException failure = assertThrows(
                ResponseStatusException.class, () -> service.getRecipeById(recipeId));

        assertEquals(HttpStatus.BAD_REQUEST, failure.getStatusCode());
    }

    @Test
    void rejectsRecipeDetailsWithoutResponseBody() {
        expectGet("/recipes/42?lang=en", withNoContent());

        assertDetailFailure(HttpStatus.BAD_GATEWAY, "The external API returned invalid recipe data.");
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"data\":[]}"})
    void rejectsRecipeDetailsWithoutDataObject(String body) {
        expectGet("/recipes/42?lang=en", json(body));

        assertDetailFailure(HttpStatus.BAD_GATEWAY, "The external API returned invalid recipe data.");
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"id\":\"42\"}", "{\"id\":43}"})
    void rejectsRecipeDetailsWithoutMatchingNumericId(String recipe) {
        expectGet("/recipes/42?lang=en", json("{\"data\":" + recipe + "}"));

        assertDetailFailure(HttpStatus.BAD_GATEWAY, "The external API returned a mismatched recipe.");
    }

    @Test
    void mapsProviderNotFoundToNotFound() {
        expectGet("/recipes/42?lang=en", withStatus(HttpStatus.NOT_FOUND));

        assertDetailFailure(HttpStatus.NOT_FOUND, "Recipe not found in external API.");
    }

    @Test
    void mapsProviderServerErrorToBadGateway() {
        expectGet("/recipes/42?lang=en", withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        assertDetailFailure(HttpStatus.BAD_GATEWAY, "Could not retrieve the recipe from the external API.");
    }

    private void expectGet(String path, ResponseCreator response) {
        server.expect(requestTo("https://recipeapi.io/api/v1" + path))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer test-key"))
                .andRespond(response);
    }

    private ResponseCreator json(String body) {
        return withSuccess(body, MediaType.APPLICATION_JSON);
    }

    private void assertDetailFailure(HttpStatus status, String reason) {
        ResponseStatusException failure = assertThrows(
                ResponseStatusException.class, () -> service.getRecipeById(42));

        assertEquals(status, failure.getStatusCode());
        assertEquals(reason, failure.getReason());
    }
}