package com.example.issuetracker.controller;

import com.example.issuetracker.dto.CreateIssueRequest;
import com.example.issuetracker.dto.IssueResponse;
import com.example.issuetracker.dto.StatusUpdateRequest;
import com.example.issuetracker.model.User;
import com.example.issuetracker.service.IssueService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/issues")
public class IssueController {
    private final IssueService issueService;
    public IssueController(IssueService issueService) { this.issueService = issueService; }

    @PostMapping
    @PreAuthorize("hasRole('EMPLOYEE')")
    @ResponseStatus(HttpStatus.CREATED)
    public IssueResponse create(@Valid @RequestBody CreateIssueRequest request,
                                @AuthenticationPrincipal User user) {
        return issueService.create(request, user);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'ADMIN')")
    public List<IssueResponse> getIssues(@AuthenticationPrincipal User user) {
        return issueService.getIssues(user);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'ADMIN')")
    public IssueResponse getIssue(@PathVariable String id, @AuthenticationPrincipal User user) {
        return issueService.getIssue(id, user);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public IssueResponse updateStatus(@PathVariable String id,
                                      @Valid @RequestBody StatusUpdateRequest request) {
        return issueService.updateStatus(id, request.status());
    }
}
