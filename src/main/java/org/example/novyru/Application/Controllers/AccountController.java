package org.example.novyru.Application.Controllers;

import lombok.RequiredArgsConstructor;

import org.example.novyru.Application.DTOs.UserDTOs.AccountResponseDto;
import org.example.novyru.Application.Services.AccountService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.SessionAttribute;

import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/users/{userId}/account")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;

    @GetMapping
    public ResponseEntity<AccountResponseDto> getAccount(

            @PathVariable int userId,

            @SessionAttribute(
                    name = "authenticatedUserId",
                    required = false
            ) Integer authenticatedUserId

    ) {

        // User must be logged in

        if (authenticatedUserId == null) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Please log in."
            );
        }

        // User can only access their own account

        if (authenticatedUserId.intValue() != userId) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot access another user's account."
            );
        }

        return ResponseEntity.ok(
                accountService.getAccount(userId)
        );
    }
}