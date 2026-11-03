
package com.codeguard.backend.dto.response;

import com.codeguard.backend.entity.User;

import java.time.LocalDateTime;

public record UserProfileResponse(
        String fullName,
        String email,
        String role,
        LocalDateTime createdAt
) {
    public static UserProfileResponse from(User user) {
        return new UserProfileResponse(
                user.getFullName(),
                user.getEmail(),
                user.getRole().name(),
                user.getCreatedAt()
        );
    }
}
