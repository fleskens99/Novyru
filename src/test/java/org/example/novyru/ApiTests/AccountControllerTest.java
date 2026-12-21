package org.example.novyru.ControllerTests;

import org.example.novyru.Application.Controllers.AccountController;
import org.example.novyru.Application.DTOs.UserDTOs.AccountResponseDto;
import org.example.novyru.Application.DTOs.UserDTOs.UserResponseDto;
import org.example.novyru.Application.Services.AccountService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AccountControllerTest {

    private final AccountService accountService = mock(AccountService.class);
    private final AccountController controller = new AccountController(accountService);

    @Test
    void getAccount_WithOwnAccount_ShouldReturn200() {
        // Arrange
        AccountResponseDto account = new AccountResponseDto(
                new UserResponseDto(1, "Alex", "alex@example.com"),
                new AccountResponseDto.Statistics(0, 0, 0),
                List.of()
        );
        when(accountService.getAccount(1)).thenReturn(account);

        // Act
        ResponseEntity<AccountResponseDto> response = controller.getAccount(1, 1);

        // Assert
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(account, response.getBody());
    }

    @Test
    void getAccount_WithoutLogin_ShouldThrow401() {
        // Act & Assert
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.getAccount(1, null)
        );

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
        verifyNoInteractions(accountService);
    }

    @Test
    void getAccount_WithAnotherUsersAccount_ShouldThrow403() {
        // Act & Assert
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.getAccount(1, 2)
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verifyNoInteractions(accountService);
    }
}
