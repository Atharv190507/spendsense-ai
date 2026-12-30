package com.spendsense.user;

import java.time.Instant;

public final class UserDtos {

    private UserDtos() {}

    public record UserProfileResponse(
            Long id,
            String name,
            String email,
            Role role,
            Instant createdAt
    ) {
        public static UserProfileResponse from(User user) {
            return new UserProfileResponse(
                    user.getId(),
                    user.getName(),
                    user.getEmail(),
                    user.getRole(),
                    user.getCreatedAt()
            );
        }
    }
}
