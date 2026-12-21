package org.example.novyru.ServiceTests;

import org.example.novyru.Application.DTOs.RecipeDto;
import org.example.novyru.Application.DTOs.RecipeResponseDto;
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
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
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

    @Test
    void constructsServiceUsingTheDefaultRestClientBuilder() {
        assertNotNull(new ExternalRecipeService("test-key"));
    }

    @Test
    void keepsStringKeysAndSkipsNonStringKeysInRecipeDetails() {
        RestClient.Builder builder = mock(RestClient.Builder.class, RETURNS_DEEP_STUBS);

        RestClient client = builder
                .baseUrl("https://recipeapi.io/api/v1")
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer test-key")
                .build();

        Map<Object, Object> providerRecipe = Map.of(
                "id", 42L,
                "name", "Tomato soup",
                7, "ignored"
        );

        when(client.get()
                .uri("/recipes/{id}?lang=en", 42)
                .retrieve()
                .body(Map.class))
                .thenReturn(Map.of("data", providerRecipe));

        ExternalRecipeService serviceWithMockClient =
                new ExternalRecipeService("test-key", builder);

        assertEquals(
                Map.of("id", 42L, "name", "Tomato soup"),
                serviceWithMockClient.getRecipeById(42)
        );
    }

    @Test
    void propagatesProviderServerErrorWhenListingRecipes() {
        expectGet("/recipes?lang=en", withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        HttpServerErrorException failure =
                assertThrows(HttpServerErrorException.class, () -> service.getRecipes());

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, failure.getStatusCode());
    }

    @Test
    void propagatesConnectionFailureWhenListingRecipes() {
        expectGet("/recipes?lang=en", withException(new IOException("Connection reset")));

        assertThrows(ResourceAccessException.class, () -> service.getRecipes());
    }

    @Test
    void propagatesConnectionFailureWhenRetrievingRecipeDetails() {
        expectGet("/recipes/42?lang=en", withException(new IOException("Connection reset")));

        assertThrows(ResourceAccessException.class, () -> service.getRecipeById(42));
    }

    @Test
    void returnsPaginatedRecipesWithMetadata() {
        // Arrange
        expectPageGet(json("""
                {
                    "data": [{"id": 42, "name": "Tomato soup"}],
                    "meta": {"current_page": 2, "last_page": 3, "per_page": 9, "total": 25}
                }
                """));

        // Act
        RecipeResponseDto response = service.getRecipesPage(2, 9);

        // Assert
        assertEquals(1, response.getData().size());
        assertEquals(42, response.getData().getFirst().getId());
        assertEquals(2, response.getMeta().getCurrentPage());
        assertEquals(3, response.getMeta().getLastPage());
        assertEquals(9, response.getMeta().getPerPage());
        assertEquals(25L, response.getMeta().getTotal());
    }

    @Test
    void rejectsPaginatedResponseWithoutBody() {
        expectPageGet(withNoContent());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> service.getRecipesPage(2, 9));

        assertEquals(HttpStatus.BAD_GATEWAY, exception.getStatusCode());
    }

    @Test
    void rejectsPaginatedResponseWithoutData() {
        expectPageGet(json("""
                {"meta": {"current_page": 2}}
                """));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> service.getRecipesPage(2, 9));

        assertEquals(HttpStatus.BAD_GATEWAY, exception.getStatusCode());
    }

    @Test
    void rejectsPaginatedResponseWithoutMetadata() {
        expectPageGet(json("""
                {"data": []}
                """));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> service.getRecipesPage(2, 9));

        assertEquals(HttpStatus.BAD_GATEWAY, exception.getStatusCode());
    }

    private void expectPageGet(ResponseCreator response) {
        server.expect(request -> assertEquals("/api/v1/recipes", request.getURI().getPath()))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer test-key"))
                .andExpect(queryParam("lang", "en"))
                .andExpect(queryParam("page", "2"))
                .andExpect(queryParam("per_page", "9"))
                .andRespond(response);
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