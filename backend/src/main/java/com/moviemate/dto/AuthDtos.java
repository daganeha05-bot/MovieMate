package com.moviemate.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank(message = "Full name is required.")
            @Size(min = 2, max = 100, message = "Full name must be between 2 and 100 characters.")
            String fullName,

            @NotBlank(message = "Email is required.")
            @Email(message = "Please enter a valid email address.")
            @Size(max = 150)
            String email,

            @NotBlank(message = "Password is required.")
            @Size(min = 6, max = 100, message = "Password must be at least 6 characters.")
            String password,

            @Pattern(regexp = "^$|^[+]?[0-9\\s-]{7,15}$", message = "Please enter a valid phone number.")
            String phone
    ) {}

    public record LoginRequest(
            @NotBlank(message = "Email is required.")
            @Email(message = "Please enter a valid email address.")
            String email,

            @NotBlank(message = "Password is required.")
            String password
    ) {}

    public record UserResponse(
            Long id,
            String fullName,
            String email,
            String phone,
            List<String> roles
    ) {}

    public record AuthResponse(
            String message,
            UserResponse user,
            String token
    ) {}
}
