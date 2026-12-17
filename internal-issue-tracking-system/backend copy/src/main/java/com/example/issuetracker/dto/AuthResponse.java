package com.example.issuetracker.dto;

import com.example.issuetracker.model.Role;

public record AuthResponse(
        String token,
        String tokenType,
        long expiresIn,
        String id,
        String name,
        String email,
        Role role
) {}
