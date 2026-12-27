package org.example.novyru.ServiceTests;

import org.example.novyru.Application.DTOs.CreateRecipeRequest;
import org.example.novyru.Application.DTOs.CreateRecipeRequest.IngredientInput;
import org.example.novyru.Application.Mappers.RecipeDtoMapper;
import org.example.novyru.Application.Services.PersonalRecipeService;
import org.example.novyru.Domain.Interfaces.Repositories.IRecipeRepository;
import org.example.novyru.Domain.Models.Recipe;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class PersonalRecipeServiceTest {

    private final IRecipeRepository repository = mock(IRecipeRepository.class);
    private final RecipeDtoMapper mapper = mock(RecipeDtoMapper.class);
    private final PersonalRecipeService service = new PersonalRecipeService(repository, mapper);

    private final CreateRecipeRequest request = requestWithQuantity(200.0);
    private final Recipe recipe = new Recipe();

    @Test
    @Order(1)
    void createsPersonalRecipeAndReturnsGeneratedId() {
        when(mapper.fromCreateRequest(request)).thenReturn(recipe);
        when(repository.createPersonal(7, recipe)).thenReturn(OptionalInt.of(42));

        int id = service.create(7, request);

        assertEquals(42, id);
        verify(mapper).fromCreateRequest(request);
        verify(repository).createPersonal(eq(7), same(recipe));
    }

    @ParameterizedTest
    @Order(2)
    @NullSource
    @ValueSource(ints = {0, -1})
    void rejectsMissingOrInvalidUserId(Integer userId) {
        var error = assertThrows(ResponseStatusException.class,
                () -> service.create(userId, request));

        assertEquals(HttpStatus.UNAUTHORIZED, error.getStatusCode());
        assertEquals("Please log in.", error.getReason());
        verifyNoInteractions(mapper, repository);
    }

    @ParameterizedTest
    @Order(3)
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void rejectsNonFiniteQuantityBeforeMapping(double quantity) {
        var invalid = requestWithQuantity(quantity);

        var error = assertThrows(ResponseStatusException.class,
                () -> service.create(7, invalid));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        assertEquals("Invalid ingredient quantity.", error.getReason());
        verifyNoInteractions(mapper, repository);
    }

    @Test
    @Order(4)
    void requiresLoginWhenUserNoLongerExists() {
        when(mapper.fromCreateRequest(request)).thenReturn(recipe);
        when(repository.createPersonal(7, recipe)).thenReturn(OptionalInt.empty());

        var error = assertThrows(ResponseStatusException.class,
                () -> service.create(7, request));

        assertEquals(HttpStatus.UNAUTHORIZED, error.getStatusCode());
        assertEquals("Please log in.", error.getReason());
        verify(repository).createPersonal(7, recipe);
    }

    @Test
    @Order(5)
    void translatesDatabaseFailureAndPreservesCause() {
        var failure = new DataIntegrityViolationException("Database failure");
        when(mapper.fromCreateRequest(request)).thenReturn(recipe);
        when(repository.createPersonal(7, recipe)).thenThrow(failure);

        var error = assertThrows(ResponseStatusException.class,
                () -> service.create(7, request));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, error.getStatusCode());
        assertEquals("Could not save the recipe.", error.getReason());
        assertSame(failure, error.getCause());
    }

    @Test
    @Order(6)
    void deletesUsingSessionOwnerAndRecipeId() {
        when(repository.deletePersonal(7, 42)).thenReturn(true);

        service.delete(7, 42);

        verify(repository).deletePersonal(7, 42);
    }

    @ParameterizedTest
    @Order(7)
    @NullSource
    @ValueSource(ints = {0, -1})
    void rejectsInvalidSession(Integer userId) {
        var error = assertThrows(ResponseStatusException.class, () -> service.delete(userId, 42));

        assertEquals(HttpStatus.UNAUTHORIZED, error.getStatusCode());
        verifyNoInteractions(repository);
    }

    @ParameterizedTest
    @Order(8)
    @ValueSource(ints = {0, -1})
    void rejectsInvalidRecipeId(int recipeId) {
        var error = assertThrows(ResponseStatusException.class, () -> service.delete(7, recipeId));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verifyNoInteractions(repository);
    }

    @Test
    @Order(9)
    void returnsNotFoundWhenNothingWasDeleted() {
        when(repository.deletePersonal(7, 42)).thenReturn(false);

        var error = assertThrows(ResponseStatusException.class, () -> service.delete(7, 42));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }

    @Test
    @Order(10)
    void translatesDatabaseFailure() {
        var cause = new DataIntegrityViolationException("Database failure");
        when(repository.deletePersonal(7, 42)).thenThrow(cause);

        var error = assertThrows(ResponseStatusException.class, () -> service.delete(7, 42));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, error.getStatusCode());
        assertEquals("Could not delete the recipe.", error.getReason());
        assertSame(cause, error.getCause());
    }

    // Edit a personal recipe
    @Test
    @Order(11)
    void updatesTheMappedRecipeForTheSessionOwner() {
        when(mapper.fromCreateRequest(request)).thenReturn(recipe);
        when(repository.updatePersonal(7, 42, recipe)).thenReturn(true);

        service.update(7, 42, request);

        verify(repository).updatePersonal(eq(7), eq(42), same(recipe));
    }

    @ParameterizedTest
    @Order(12)
    @NullSource
    @ValueSource(ints = {0, -1})
    void rejectsEditWithoutValidSession(Integer userId) {
        var error = assertThrows(ResponseStatusException.class,
                () -> service.update(userId, 42, request));
        assertEquals(HttpStatus.UNAUTHORIZED, error.getStatusCode());
        verifyNoInteractions(mapper, repository);
    }

    @ParameterizedTest
    @Order(13)
    @ValueSource(ints = {0, -1})
    void rejectsEditWithInvalidId(int id) {
        var error = assertThrows(ResponseStatusException.class,
                () -> service.update(7, id, request));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verifyNoInteractions(mapper, repository);
    }

    @ParameterizedTest
    @Order(14)
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void rejectsNonFiniteQuantityOnEdit(double quantity) {
        var invalid = requestWithQuantity(quantity);
        var error = assertThrows(ResponseStatusException.class,
                () -> service.update(7, 42, invalid));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verifyNoInteractions(mapper, repository);
    }

    @Test
    @Order(15)
    void unavailableRecipeReturnsNotFoundOnEdit() {
        when(mapper.fromCreateRequest(request)).thenReturn(recipe);
        when(repository.updatePersonal(7, 42, recipe)).thenReturn(false);

        var error = assertThrows(ResponseStatusException.class,
                () -> service.update(7, 42, request));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verify(repository).updatePersonal(7, 42, recipe);
    }

    @Test
    @Order(16)
    void translatesUpdateFailureAndPreservesCause() {
        var cause = new DataIntegrityViolationException("Update failed");
        when(mapper.fromCreateRequest(request)).thenReturn(recipe);
        when(repository.updatePersonal(7, 42, recipe)).thenThrow(cause);

        var error = assertThrows(ResponseStatusException.class,
                () -> service.update(7, 42, request));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, error.getStatusCode());
        assertEquals("Could not update the recipe.", error.getReason());
        assertSame(cause, error.getCause());
    }

    private CreateRecipeRequest requestWithQuantity(double quantity) {
        return new CreateRecipeRequest(
                "Pasta",
                "Quick lunch",
                "Easy",
                List.of(
                        new IngredientInput("Water", null, "L", 1.0),
                        new IngredientInput("Pasta", null, "g", quantity)
                ),
                List.of("Boil water.", "Add pasta.")
        );
    }
}
