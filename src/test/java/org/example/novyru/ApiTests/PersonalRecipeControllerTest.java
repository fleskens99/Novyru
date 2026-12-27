package org.example.novyru.ApiTests;

import org.example.novyru.Application.Controllers.PersonalRecipeController;
import org.example.novyru.Application.DTOs.CreateRecipeRequest;
import org.example.novyru.Application.Services.PersonalRecipeService;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class PersonalRecipeControllerTest {

    private static final String URL = "/api/recipes";
    private static final String SESSION_KEY = "authenticatedUserId";
    private static final String BODY = """
            {
              "name": "Pasta",
              "description": "Quick lunch",
              "difficulty": "Easy",
              "ingredients": [{"name": "Pasta", "quantity": 200, "unit": "g"}],
              "instructions": ["Boil water.", "Add pasta."]
            }
            """;

    private final PersonalRecipeService service = mock(PersonalRecipeService.class);
    private MockMvc mvc;

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.standaloneSetup(new PersonalRecipeController(service)).build();
    }

    @Test
    @Order(1)
    void returnsCreatedIdAndPassesSessionUserAndBodyToService() throws Exception {
        when(service.create(eq(7), any(CreateRecipeRequest.class))).thenReturn(42);

        mvc.perform(post(URL).sessionAttr(SESSION_KEY, 7)
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(42));

        var captor = ArgumentCaptor.forClass(CreateRecipeRequest.class);
        verify(service).create(eq(7), captor.capture());
        var request = captor.getValue();
        assertEquals("Pasta", request.name());
        assertEquals("Quick lunch", request.description());
        assertEquals("Easy", request.difficulty());
        assertEquals("Pasta", request.ingredients().getFirst().name());
        assertEquals(200.0, request.ingredients().getFirst().quantity().doubleValue());
        assertEquals(List.of("Boil water.", "Add pasta."), request.instructions());
    }

    @Test
    @Order(2)
    void passesNullWithoutSessionAndReturnsUnauthorized() throws Exception {
        when(service.create(isNull(), any(CreateRecipeRequest.class)))
                .thenThrow(new ResponseStatusException(HttpStatus.UNAUTHORIZED));

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());

        verify(service).create(isNull(), any(CreateRecipeRequest.class));
    }

    @ParameterizedTest
    @Order(3)
    @ValueSource(strings = {
            """
            {"name":" ", "ingredients":[{"name":"Salt","quantity":1}], "instructions":["Mix"]}
            """,
            """
            {"name":"Soup", "ingredients":[], "instructions":["Mix"]}
            """,
            """
            {"name":"Soup", "ingredients":[{"name":"Salt","quantity":-1}], "instructions":["Mix"]}
            """,
            """
            {"name":"Soup", "ingredients":[{"name":"Salt"}], "instructions":["Mix"]}
            """,
            """
            {"name":"Soup", "ingredients":[{"name":"Salt","quantity":1}], "instructions":[" "]}
            """
    })
    void rejectsInvalidInputBeforeCallingService(String body) throws Exception {
        mvc.perform(post(URL).sessionAttr(SESSION_KEY, 7)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    @Order(4)
    void rejectsMalformedJson() throws Exception {
        mvc.perform(post(URL).sessionAttr(SESSION_KEY, 7)
                        .contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    @Order(5)
    void rejectsNonJsonContent() throws Exception {
        mvc.perform(post(URL).sessionAttr(SESSION_KEY, 7)
                        .contentType(MediaType.TEXT_PLAIN).content(BODY))
                .andExpect(status().isUnsupportedMediaType());

        verifyNoInteractions(service);
    }

    @Test
    @Order(6)
    void returnsServerErrorWhenSaveFails() throws Exception {
        when(service.create(eq(7), any(CreateRecipeRequest.class)))
                .thenThrow(new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR));

        mvc.perform(post(URL).sessionAttr(SESSION_KEY, 7)
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isInternalServerError());
    }
}
