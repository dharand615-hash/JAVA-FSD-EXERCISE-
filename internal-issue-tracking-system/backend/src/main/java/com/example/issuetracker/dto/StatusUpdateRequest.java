package com.example.issuetracker.dto;

import com.example.issuetracker.model.IssueStatus;
import jakarta.validation.constraints.NotNull;

public record StatusUpdateRequest(@NotNull(message = "Status is required") IssueStatus status) {}
