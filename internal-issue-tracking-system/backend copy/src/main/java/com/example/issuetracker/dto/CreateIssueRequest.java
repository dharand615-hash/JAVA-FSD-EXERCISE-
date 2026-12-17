package com.example.issuetracker.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateIssueRequest(
        @NotBlank(message = "Issue title is required") @Size(max = 120, message = "Title cannot exceed 120 characters") String title,
        @NotBlank(message = "Issue description is required") @Size(max = 5000, message = "Description cannot exceed 5000 characters") String description
) {}
