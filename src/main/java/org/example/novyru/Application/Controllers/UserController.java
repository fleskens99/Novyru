package org.example.novyru.Application.Controllers;

import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import lombok.RequiredArgsConstructor;

import org.example.novyru.Application.Services.UserService;

import org.example.novyru.Application.DTOs.UserDTOs.RegisterUserDto;
import org.example.novyru.Application.DTOs.UserDTOs.LoginUserDto;
import org.example.novyru.Application.DTOs.UserDTOs.UserResponseDto;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    // POST /api/users
    // Creates a new user account

    @PostMapping
    public ResponseEntity<UserResponseDto> registerUser(

            @Valid @RequestBody RegisterUserDto dto

    ) {

        UserResponseDto user =
                userService.registerUser(dto);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(user);
    }

    // POST /api/users/login
    // Verifies the user's login credentials

    @PostMapping("/login")
    public ResponseEntity<UserResponseDto> loginUser(

            @Valid @RequestBody LoginUserDto dto,
            HttpServletRequest request

    ) {

        UserResponseDto user =
                userService.loginUser(dto);

        // Replace any previous login session

        HttpSession previousSession =
                request.getSession(false);

        if (previousSession != null) {
            previousSession.invalidate();
        }

        // Store the authenticated user ID on the server

        request.getSession(true).setAttribute(
                "authenticatedUserId",
                user.getId()
        );

        return ResponseEntity.ok(user);
    }

    // POST /api/users/logout
    // Ends the authenticated user's session

    @PostMapping("/logout")
    public ResponseEntity<Void> logoutUser(
            HttpServletRequest request
    ) {

        HttpSession session =
                request.getSession(false);

        if (session != null) {
            session.invalidate();
        }

        return ResponseEntity.noContent().build();
    }
}