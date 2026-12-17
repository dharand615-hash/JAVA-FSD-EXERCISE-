package com.example.issuetracker.dto;

import com.example.issuetracker.model.Role;

public record UserResponse(String id, String name, String email, Role role) {}
