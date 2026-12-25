package org.example.novyru.Application.Controllers;

import lombok.RequiredArgsConstructor;
import org.example.novyru.Application.DTOs.UserDTOs.AccountResponseDto;
import org.example.novyru.Application.Services.AccountService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users/{userId}/account")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;

    @GetMapping
    public ResponseEntity<AccountResponseDto> getAccount(
            @PathVariable int userId,
            @SessionAttribute(name = "authenticatedUserId", required = false)
            Integer authenticatedUserId) {

        if (authenticatedUserId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        if (authenticatedUserId != userId) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        return ResponseEntity.ok(accountService.getAccount(userId));
    }
}
