package com.nexus.auth.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 255, message = "Full name must be between 2 and 255 characters")
        String fullName,

        @NotBlank(message = "Email address is required")
        @Email(message = "Email address must be valid")
        @Size(max = 320, message = "Email address must not exceed 320 characters")
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 128, message = "Password must be between 8 and 128 characters")
        @Pattern(
                regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).+$",
                message = "Password must contain at least one uppercase letter, one lowercase letter, and one number"
        )
        String password,

        @NotNull(message = "Age confirmation is required")
        @AssertTrue(message = "You must confirm that you meet the minimum legal age requirement")
        Boolean ageConfirmed,

        @NotNull(message = "Terms of Service acceptance is required")
        @AssertTrue(message = "You must accept the Terms of Service")
        Boolean termsAccepted,

        @NotNull(message = "Privacy Policy acceptance is required")
        @AssertTrue(message = "You must accept the Privacy Policy")
        Boolean privacyAccepted,

        @Size(max = 32, message = "Terms version must not exceed 32 characters")
        String termsVersion
) {
    public RegisterRequest(String fullName, String email, String password) {
        this(fullName, email, password, true, true, true, "2026-12");
    }
}
