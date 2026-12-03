// Response DTO for authenticated user profile; returned by UserController and embedded in AuthResponse.
package com.yourname.tradewise.model.dto.response;

import com.yourname.tradewise.model.entity.User;

public record UserResponse(
        Long id,
        String email,
        String fullName,
        String avatarUrl,
        String authProvider
) {
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getAvatarUrl(),
                user.getAuthProvider()
        );
    }
}
