package com.mwus.dto;

import com.mwus.entity.*;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;

/** Request/response shapes for authentication and profile endpoints. */
public final class AuthDtos {
    private AuthDtos() { }

    public record RegisterRequest(
            @NotBlank(message = "Full name is required") @Size(max = 100, message = "Full name is too long") String fullName,
            @NotBlank(message = "Email is required") @Email(message = "Enter a valid email address")
            @Size(max = 255, message = "Email is too long") String email,
            @NotBlank(message = "Password is required")
            @Size(min = 8, max = 72, message = "Password must be 8-72 characters")
            @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).*$", message = "Password must contain a letter and a digit") String password,
            @NotBlank(message = "Please confirm your password") String confirmPassword) { }

    public record LoginRequest(
            @NotBlank(message = "Email is required") String email,
            @NotBlank(message = "Password is required") String password) { }

    public record UserResponse(Long id, String fullName, String email, Role role, AccountStatus accountStatus,
                               String anonymousAlias, LocalDateTime createdAt) {
        public static UserResponse from(User u) {
            return new UserResponse(u.getId(), u.getFullName(), u.getEmail(), u.getRole(),
                    u.getAccountStatus(), u.getAnonymousAlias(), u.getCreatedAt());
        }
    }

    public record LoginResponse(String token, LocalDateTime expiresAt, UserResponse user) { }

    public record UpdateProfileRequest(
            @NotBlank(message = "Full name is required") @Size(max = 100, message = "Full name is too long") String fullName,
            @NotBlank(message = "Alias is required")
            @Pattern(regexp = "^[A-Za-z0-9_-]{3,30}$", message = "Alias must be 3-30 letters, digits, - or _") String anonymousAlias) { }

    public record ChangePasswordRequest(
            @NotBlank(message = "Current password is required") String currentPassword,
            @NotBlank(message = "New password is required")
            @Size(min = 8, max = 72, message = "Password must be 8-72 characters")
            @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).*$", message = "Password must contain a letter and a digit") String newPassword,
            @NotBlank(message = "Please confirm the new password") String confirmPassword) { }
}
