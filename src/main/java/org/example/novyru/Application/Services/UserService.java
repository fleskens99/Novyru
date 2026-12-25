package org.example.novyru.Application.Services;

import at.favre.lib.crypto.bcrypt.BCrypt;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.example.novyru.Application.DTOs.UserDTOs.LoginUserDto;
import org.example.novyru.Application.DTOs.UserDTOs.RegisterUserDto;
import org.example.novyru.Application.DTOs.UserDTOs.UserResponseDto;
import org.example.novyru.Application.Mappers.UserDtoMapper;
import org.example.novyru.Domain.Exceptions.User.DuplicateEmailException;
import org.example.novyru.Domain.Exceptions.User.InvalidCredentialsException;
import org.example.novyru.Domain.Exceptions.User.InvalidRegistrationException;
import org.example.novyru.Domain.Interfaces.Repositories.IUserRepository;
import org.example.novyru.Domain.Models.User;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.Locale;

@Service
@RequiredArgsConstructor
@Validated
public class UserService {

    private final IUserRepository userRepository;
    private final UserDtoMapper userDtoMapper;

    private static final int BCRYPT_COST = 12;

    public UserResponseDto registerUser(
            @NotNull(message = "Registration data is required.") @Valid RegisterUserDto dto) {

        if (dto == null || isBlank(dto.getName()) || isBlank(dto.getEmail()) || isBlank(dto.getPassword())) {
            throw new InvalidRegistrationException("Registration data is required.");
        }

        String passwordHash = BCrypt.withDefaults()
                .hashToString(BCRYPT_COST, dto.getPassword().toCharArray());

        User user = userDtoMapper.toModel(dto, dto.getEmail(), passwordHash);

        if (!userRepository.save(user)) {
            throw new DuplicateEmailException("Please use another email address.");
        }

        return new UserResponseDto(null, user.getName(), user.getEmail());
    }

    public UserResponseDto loginUser(
            @NotNull(message = "Login data is required.") @Valid LoginUserDto dto) {

        if (dto == null || isBlank(dto.getEmail()) || isBlank(dto.getPassword())) {
            throw new InvalidCredentialsException("Please provide valid credentials.");
        }

        String email = dto.getEmail().trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new InvalidCredentialsException("Please try again."));

        boolean validPassword = BCrypt.verifyer()
                .verify(dto.getPassword().toCharArray(), user.getPasswordHash()).verified;

        if (!validPassword) {
            throw new InvalidCredentialsException("Please try again.");
        }

        return userDtoMapper.toResponse(user);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
