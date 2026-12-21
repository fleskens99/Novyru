package org.example.novyru.ApiTests;

import org.example.novyru.Application.Controllers.UserController;
import org.example.novyru.Application.DTOs.UserDTOs.*;
import org.example.novyru.Application.Exceptions.ApiExceptionHandler;
import org.example.novyru.Application.Services.UserService;
import org.example.novyru.Domain.Exceptions.User.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {
    @Mock private UserService service;
    private MockMvc mvc;
    private static final String REGISTER = "{\"name\":\"Alex\",\"email\":\"alex@example.com\",\"password\":\"ExamplePassword123\"}";
    private static final String LOGIN = "{\"email\":\"alex@example.com\",\"password\":\"ExamplePassword123\"}";
    @BeforeEach void setup() {
        mvc = MockMvcBuilders.standaloneSetup(new UserController(service))
                .setControllerAdvice(new ApiExceptionHandler()).build();
    }
    @Test void registrationReturns201WithoutPassword() throws Exception {
        when(service.registerUser(any(RegisterUserDto.class))).thenReturn(new UserResponseDto(null,"Alex","alex@example.com"));
        mvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content(REGISTER))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.name").value("Alex"))
                .andExpect(jsonPath("$.email").value("alex@example.com"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist()).andExpect(jsonPath("$.password").doesNotExist());
    }
    @Test
    void duplicateEmailReturns409() throws Exception {
        when(service.registerUser(any(RegisterUserDto.class)))
                .thenThrow(new DuplicateEmailException(
                        "Please use another email address."
                ));

        mvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REGISTER))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(
                        "Email is already registered. Please use another email address."
                ));
    }
    @Test void missingRequestBodyReturns400() throws Exception {
        mvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON)).andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }
    @Test void loginReturns200WithoutPassword() throws Exception {
        when(service.loginUser(any(LoginUserDto.class))).thenReturn(new UserResponseDto(1,"Alex","alex@example.com"));
        mvc.perform(post("/api/users/login").contentType(MediaType.APPLICATION_JSON).content(LOGIN))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.passwordHash").doesNotExist()).andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(request().sessionAttribute("authenticatedUserId", 1));
    }
    @Test
    void loginWithExistingSessionShouldReplaceSession() throws Exception {
        // Arrange
        MockHttpSession previousSession = new MockHttpSession();
        previousSession.setAttribute("authenticatedUserId", 2);

        when(service.loginUser(any(LoginUserDto.class)))
                .thenReturn(new UserResponseDto(1, "Alex", "alex@example.com"));

        // Act
        MvcResult result = mvc.perform(post("/api/users/login")
                        .session(previousSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(LOGIN))
                .andExpect(status().isOk())
                .andExpect(request().sessionAttribute("authenticatedUserId", 1))
                .andReturn();

        // Assert
        assertTrue(previousSession.isInvalid());
        assertNotSame(previousSession, result.getRequest().getSession(false));
    }

    @Test void wrongCredentialsReturn401() throws Exception {
        when(service.loginUser(any(LoginUserDto.class))).thenThrow(new InvalidCredentialsException("Please try again."));
        mvc.perform(post("/api/users/login").contentType(MediaType.APPLICATION_JSON).content(LOGIN))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.message").value("Invalid email or password."));
    }
    @Test void malformedLoginJsonReturns400() throws Exception {
        mvc.perform(post("/api/users/login").contentType(MediaType.APPLICATION_JSON).content("{invalid"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void logoutWithExistingSessionShouldInvalidateSession() throws Exception {
        // Arrange
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("authenticatedUserId", 1);

        // Act
        mvc.perform(post("/api/users/logout").session(session))
                .andExpect(status().isNoContent());

        // Assert
        assertTrue(session.isInvalid());
        verifyNoInteractions(service);
    }

    @Test
    void logoutWithoutSessionShouldReturn204() throws Exception {
        // Act
        MvcResult result = mvc.perform(post("/api/users/logout"))
                .andExpect(status().isNoContent())
                .andReturn();

        // Assert
        assertNull(result.getRequest().getSession(false));
        verifyNoInteractions(service);
    }
}
