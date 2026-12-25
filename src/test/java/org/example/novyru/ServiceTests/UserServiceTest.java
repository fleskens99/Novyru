package org.example.novyru.ServiceTests;

import at.favre.lib.crypto.bcrypt.BCrypt;

import org.example.novyru.Application.DTOs.UserDTOs.LoginUserDto;
import org.example.novyru.Application.DTOs.UserDTOs.RegisterUserDto;
import org.example.novyru.Application.DTOs.UserDTOs.UserResponseDto;
import org.example.novyru.Application.Mappers.UserDtoMapper;
import org.example.novyru.Application.Services.UserService;

import org.example.novyru.Domain.Models.User;
import org.example.novyru.Domain.Exceptions.User.DuplicateEmailException;
import org.example.novyru.Domain.Exceptions.User.InvalidCredentialsException;
import org.example.novyru.Domain.Exceptions.User.InvalidRegistrationException;
import org.example.novyru.Domain.Interfaces.Repositories.IUserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mapstruct.factory.Mappers;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private IUserRepository userRepository;

    private UserDtoMapper userDtoMapper;
    private UserService userService;

    private static final String NAME = "Alex";
    private static final String EMAIL = "alex@example.com";
    private static final String PASSWORD = "MySecurePassword123!";

    @BeforeEach
    void setUp() {
        userDtoMapper = Mappers.getMapper(UserDtoMapper.class);

        userService = new UserService(
                userRepository,
                userDtoMapper
        );
    }

    // ==========================================
    // HELPERS
    // ==========================================

    private RegisterUserDto createRegistrationDto(
            String name,
            String email,
            String password
    ) {
        RegisterUserDto dto = new RegisterUserDto();

        dto.setName(name);
        dto.setEmail(email);
        dto.setPassword(password);

        return dto;
    }

    private RegisterUserDto validRegistration() {
        return createRegistrationDto(
                NAME,
                EMAIL,
                PASSWORD
        );
    }

    private LoginUserDto createLoginDto(
            String email,
            String password
    ) {
        LoginUserDto dto = new LoginUserDto();

        dto.setEmail(email);
        dto.setPassword(password);

        return dto;
    }

    private String createPasswordHash() {
        return BCrypt.withDefaults()
                .hashToString(12, PASSWORD.toCharArray());
    }

    private User createLoginUser() {
        User user = mock(User.class);

        when(user.getPasswordHash())
                .thenReturn(createPasswordHash());

        return user;
    }

    // ==========================================
    // REGISTRATION TESTS
    // ==========================================

    @Test
    void registerUser_WithValidData_ShouldSaveUser() {

        // Arrange
        when(userRepository.save(any(User.class)))
                .thenReturn(true);

        // Act
        UserResponseDto result =
                userService.registerUser(validRegistration());

        // Assert
        assertNotNull(result);
        assertEquals(NAME, result.getName());
        assertEquals(EMAIL, result.getEmail());

        verify(userRepository).save(any(User.class));
    }

    @Test
    void registerUser_ShouldSaveCorrectNameAndEmail() {

        // Arrange
        when(userRepository.save(any(User.class)))
                .thenReturn(true);

        // Act
        userService.registerUser(validRegistration());

        // Assert
        ArgumentCaptor<User> captor =
                ArgumentCaptor.forClass(User.class);

        verify(userRepository).save(captor.capture());

        User savedUser = captor.getValue();

        assertEquals(NAME, savedUser.getName());
        assertEquals(EMAIL, savedUser.getEmail());
    }

    @Test
    void registerUser_ShouldHashPasswordBeforeSaving() {

        // Arrange
        when(userRepository.save(any(User.class)))
                .thenReturn(true);

        // Act
        userService.registerUser(validRegistration());

        // Assert
        ArgumentCaptor<User> captor =
                ArgumentCaptor.forClass(User.class);

        verify(userRepository).save(captor.capture());

        String savedHash =
                captor.getValue().getPasswordHash();

        assertNotNull(savedHash);
        assertNotEquals(PASSWORD, savedHash);

        assertTrue(
                BCrypt.verifyer()
                        .verify(
                                PASSWORD.toCharArray(),
                                savedHash
                        ).verified
        );
    }

    @Test
    void registerUser_ShouldReturnNormalizedNameAndEmail() {

        // Arrange
        when(userRepository.save(any(User.class)))
                .thenReturn(true);

        RegisterUserDto dto = createRegistrationDto(
                "  Alex  ",
                "  ALEX@EXAMPLE.COM  ",
                PASSWORD
        );

        // Act
        UserResponseDto result =
                userService.registerUser(dto);

        // Assert
        assertNotNull(result);
        assertEquals(NAME, result.getName());
        assertEquals(EMAIL, result.getEmail());
    }

    @Test
    void registerUser_WithDuplicateEmail_ShouldThrowException() {

        // Arrange
        when(userRepository.save(any(User.class)))
                .thenReturn(false);

        // Act & Assert
        assertThrows(
                DuplicateEmailException.class,
                () -> userService.registerUser(validRegistration())
        );

        verify(userRepository).save(any(User.class));
    }

    @Test
    void registerUser_WithNullDto_ShouldThrowException() {

        // Act & Assert
        assertThrows(
                InvalidRegistrationException.class,
                () -> userService.registerUser(null)
        );

        verifyNoInteractions(userRepository);
    }

    @Test
    void registerUser_WhenDatabaseFails_ShouldPropagateException() {

        // Arrange
        RuntimeException databaseError =
                new RuntimeException("Database unavailable");

        when(userRepository.save(any(User.class)))
                .thenThrow(databaseError);

        // Act
        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> userService.registerUser(validRegistration())
        );

        assertSame(databaseError, exception);
    }

    @Test
    void registerUser_WithNullEmail_ShouldRejectBeforeSaving() {
        RegisterUserDto dto = createRegistrationDto(NAME, null, PASSWORD);

        assertThrows(InvalidRegistrationException.class,
                () -> userService.registerUser(dto));

        verifyNoInteractions(userRepository);
    }

    @Test
    void registerUser_WithBlankName_ShouldRejectBeforeSaving() {
        RegisterUserDto dto = createRegistrationDto(" ", EMAIL, PASSWORD);

        assertThrows(InvalidRegistrationException.class,
                () -> userService.registerUser(dto));

        verifyNoInteractions(userRepository);
    }

    @Test
    void registerUser_WithNullPassword_ShouldRejectBeforeSaving() {
        RegisterUserDto dto = createRegistrationDto(NAME, EMAIL, null);

        assertThrows(InvalidRegistrationException.class,
                () -> userService.registerUser(dto));

        verifyNoInteractions(userRepository);
    }

    // ==========================================
    // LOGIN TESTS
    // ==========================================

    @Test
    void loginUser_WithValidCredentials_ShouldLogin() {

        // Arrange
        User user = createLoginUser();

        when(user.getName()).thenReturn(NAME);
        when(user.getEmail()).thenReturn(EMAIL);

        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(user));

        LoginUserDto dto = createLoginDto(
                EMAIL,
                PASSWORD
        );

        // Act
        UserResponseDto result =
                userService.loginUser(dto);

        // Assert
        assertNotNull(result);
        assertEquals(NAME, result.getName());
        assertEquals(EMAIL, result.getEmail());

        verify(userRepository).findByEmail(EMAIL);
    }

    @Test
    void loginUser_ShouldNormalizeEmail() {

        // Arrange
        User user = createLoginUser();

        when(user.getName()).thenReturn(NAME);
        when(user.getEmail()).thenReturn(EMAIL);

        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(user));

        LoginUserDto dto = createLoginDto(
                "  ALEX@EXAMPLE.COM  ",
                PASSWORD
        );

        // Act
        UserResponseDto result =
                userService.loginUser(dto);

        // Assert
        assertNotNull(result);
        assertEquals(EMAIL, result.getEmail());

        verify(userRepository).findByEmail(EMAIL);
    }

    @Test
    void loginUser_WithWrongPassword_ShouldThrowException() {

        // Arrange
        User user = createLoginUser();

        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(user));

        LoginUserDto dto = createLoginDto(
                EMAIL,
                "WrongPassword123!"
        );

        // Act & Assert
        assertThrows(
                InvalidCredentialsException.class,
                () -> userService.loginUser(dto)
        );

        verify(userRepository).findByEmail(EMAIL);
    }

    @Test
    void loginUser_WithUnknownEmail_ShouldThrowException() {

        // Arrange
        String unknownEmail = "unknown@example.com";

        when(userRepository.findByEmail(unknownEmail))
                .thenReturn(Optional.empty());

        LoginUserDto dto = createLoginDto(
                unknownEmail,
                PASSWORD
        );

        // Act & Assert
        assertThrows(
                InvalidCredentialsException.class,
                () -> userService.loginUser(dto)
        );

        verify(userRepository).findByEmail(unknownEmail);
    }

    @Test
    void loginUser_WithNullDto_ShouldThrowException() {

        // Act & Assert
        assertThrows(
                InvalidCredentialsException.class,
                () -> userService.loginUser(null)
        );

        verifyNoInteractions(userRepository);
    }

    @Test
    void loginUser_WithEmptyEmail_ShouldThrowException() {

        // Arrange
        LoginUserDto dto = createLoginDto(
                "",
                PASSWORD
        );

        // Act & Assert
        assertThrows(
                InvalidCredentialsException.class,
                () -> userService.loginUser(dto)
        );

        verifyNoInteractions(userRepository);
    }

    @Test
    void loginUser_WithNullEmail_ShouldThrowException() {

        // Arrange
        LoginUserDto dto = createLoginDto(
                null,
                PASSWORD
        );

        // Act & Assert
        assertThrows(
                InvalidCredentialsException.class,
                () -> userService.loginUser(dto)
        );

        verifyNoInteractions(userRepository);
    }

    @Test
    void loginUser_WithBlankEmail_ShouldThrowException() {

        // Arrange
        LoginUserDto dto = createLoginDto(
                "   ",
                PASSWORD
        );

        // Act & Assert
        assertThrows(
                InvalidCredentialsException.class,
                () -> userService.loginUser(dto)
        );

        verifyNoInteractions(userRepository);
    }

    @Test
    void loginUser_WithEmptyPassword_ShouldThrowException() {

        // Arrange
        LoginUserDto dto = createLoginDto(
                EMAIL,
                ""
        );

        // Act & Assert
        assertThrows(
                InvalidCredentialsException.class,
                () -> userService.loginUser(dto)
        );

        verifyNoInteractions(userRepository);
    }

    @Test
    void loginUser_WithNullPassword_ShouldThrowException() {

        // Arrange
        LoginUserDto dto = createLoginDto(
                EMAIL,
                null
        );

        // Act & Assert
        assertThrows(
                InvalidCredentialsException.class,
                () -> userService.loginUser(dto)
        );

        verifyNoInteractions(userRepository);
    }

    @Test
    void loginUser_WithBlankPassword_ShouldRejectBeforeLookup() {
        LoginUserDto dto = createLoginDto(EMAIL, "   ");

        assertThrows(InvalidCredentialsException.class, () -> userService.loginUser(dto));

        verifyNoInteractions(userRepository);
    }

    @Test
    void loginUser_WhenDatabaseFails_ShouldPropagateException() {

        // Arrange
        RuntimeException databaseError =
                new RuntimeException("Database unavailable");

        when(userRepository.findByEmail(EMAIL))
                .thenThrow(databaseError);

        LoginUserDto dto = createLoginDto(
                EMAIL,
                PASSWORD
        );

        // Act
        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> userService.loginUser(dto)
        );

        assertSame(databaseError, exception);
    }
}