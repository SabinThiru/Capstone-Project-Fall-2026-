package com.campuspath.backend.user;

import com.campuspath.backend.university.UniversityResponse;

import jakarta.validation.constraints.*;

public final class UserDtos {

    private UserDtos() { }


    public record RegisterRequest(
            @NotNull(message = "University is required")
            Integer universityId,

            @NotBlank(message = "Full name is required")
            @Size(max = 200, message = "Full name must be at most 200 characters")
            String fullName,

            
            @NotBlank(message = "EUID is required")
            @Size(max = 50, message = "EUID must be at most 50 characters")
            String euid,

            @NotNull(message = "You must agree to the Terms and Conditions")
            @AssertTrue(message = "You must agree to the Terms and Conditions")
            Boolean acceptedTerms) { }

            public record UpdateProfileRequest(
            @NotBlank(message = "Full name is required")
            @Size(max = 200, message = "Full name must be at most 200 characters")
            String fullName) { }


    public record UserResponse(Integer id, String email, String fullName, String euid,
                               UniversityResponse university, boolean emailVerified,
                               java.time.Instant termsAcceptedAt, String termsVersion) {
        static UserResponse from(User u) {
            return new UserResponse(u.getId(), u.getEmail(), u.getFullName(), u.getEuid(),
                    UniversityResponse.from(u.getUniversity()), u.isEmailVerified(),
                    u.getTermsAcceptedAt(), u.getTermsVersion());
        }
    }

    public record SettingsResponse(String timezone, String theme, boolean notificationsEnabled,
                                   boolean emailRemindersEnabled, int defaultReminderMinutes,
                                   String colorPalette) {
        static SettingsResponse from(UserSettings s) {
            return new SettingsResponse(s.getTimezone(), s.getTheme(), s.isNotificationsEnabled(),
                    s.isEmailRemindersEnabled(), s.getDefaultReminderMinutes(), s.getColorPalette());
        }
    }


    public record UpdateSettingsRequest(
            @NotBlank @Size(max = 50) String timezone,
            @NotBlank @Pattern(regexp = "light|dark|system", message = "Theme must be light, dark or system") String theme,
            @NotNull Boolean notificationsEnabled,
            @NotNull Boolean emailRemindersEnabled,
            @NotNull @Min(0) @Max(10080) Integer defaultReminderMinutes,
            @Pattern(regexp = "green|contrast|pink|purple|red|blue|orange",
                    message = "Color palette must be green, contrast, pink, purple, red, blue or orange")
            String colorPalette) { }
}