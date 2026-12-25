package org.example.novyru.ApiTests;

import org.example.novyru.Application.Controllers.AccountController;
import org.example.novyru.Application.DTOs.UserDTOs.AccountResponseDto;
import org.example.novyru.Application.DTOs.UserDTOs.UserResponseDto;
import org.example.novyru.Application.Services.AccountService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertNull;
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
    void getAccount_WithoutLogin_ShouldReturn401() {
        // Act & Assert
        ResponseEntity<AccountResponseDto> response = controller.getAccount(1, null);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertNull(response.getBody());
        verifyNoInteractions(accountService);
    }

    @Test
    void getAccount_WithAnotherUsersAccount_ShouldReturn403() {
        // Act & Assert
        ResponseEntity<AccountResponseDto> response = controller.getAccount(1, 2);

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertNull(response.getBody());
        verifyNoInteractions(accountService);
    }
}
