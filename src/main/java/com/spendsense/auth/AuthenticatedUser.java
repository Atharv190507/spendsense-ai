package com.spendsense.auth;

import com.spendsense.user.Role;

public record AuthenticatedUser(
        Long id,
        String email,
        String name,
        Role role
) {}
