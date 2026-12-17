package com.example.issuetracker.dto;

import com.example.issuetracker.model.IssueStatus;
import java.time.Instant;

public record IssueResponse(
        String id,
        String title,
        String description,
        String createdByEmail,
        String createdByName,
        IssueStatus status,
        Instant createdAt,
        Instant updatedAt
) {}
