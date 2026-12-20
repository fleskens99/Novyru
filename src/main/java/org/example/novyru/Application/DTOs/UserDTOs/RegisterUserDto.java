package org.example.novyru.Application.DTOs.UserDTOs;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Getter
@Setter
public class RegisterUserDto {

    @NotBlank(message = "Name is required.")
    @Size(
            min = 2,
            max = 80,
            message = "Name must contain 2 to 80 characters."
    )
    private String name;

    @NotBlank(message = "Email is required.")
    @Email(message = "Please enter a valid email address.")
    private String email;

    @NotBlank(message = "Password is required.")
    @Size(
            min = 12,
            message = "Password must contain at least 12 characters."
    )
    private String password;

    // Remove unnecessary spaces from the name
    public void setName(String name) {
        this.name = name == null ? null : name.trim();
    }

    // Normalize email address
    public void setEmail(String email) {
        this.email = email == null
                ? null
                : email.trim().toLowerCase(Locale.ROOT);
    }

    // Validate password byte length
    @AssertTrue(message = "Password cannot exceed 72 UTF-8 bytes.")
    public boolean isPasswordByteLengthValid() {
        return password == null ||
                password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}