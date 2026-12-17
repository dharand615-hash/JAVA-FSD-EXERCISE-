package com.example.issuetracker.service;

import com.example.issuetracker.dto.CreateIssueRequest;
import com.example.issuetracker.dto.IssueResponse;
import com.example.issuetracker.model.Issue;
import com.example.issuetracker.model.IssueStatus;
import com.example.issuetracker.model.Role;
import com.example.issuetracker.model.User;
import com.example.issuetracker.repository.IssueRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

@Service
public class IssueService {
    private final IssueRepository issueRepository;

    public IssueService(IssueRepository issueRepository) {
        this.issueRepository = issueRepository;
    }

    public IssueResponse create(CreateIssueRequest request, User employee) {
        Issue issue = new Issue();
        issue.setTitle(request.title().trim());
        issue.setDescription(request.description().trim());
        issue.setCreatedByEmail(employee.getEmail());
        issue.setCreatedByName(employee.getName());
        issue.setStatus(IssueStatus.OPEN);
        issue.setCreatedAt(Instant.now());
        issue.setUpdatedAt(issue.getCreatedAt());
        return toResponse(issueRepository.save(issue));
    }

    public List<IssueResponse> getIssues(User user) {
        List<Issue> issues = user.getRole() == Role.ADMIN
                ? issueRepository.findAllByOrderByCreatedAtDesc()
                : issueRepository.findByCreatedByEmailOrderByCreatedAtDesc(user.getEmail());
        return issues.stream().map(this::toResponse).toList();
    }

    public IssueResponse getIssue(String id, User user) {
        Issue issue = findIssue(id);
        verifyCanView(issue, user);
        return toResponse(issue);
    }

    public IssueResponse updateStatus(String id, IssueStatus requestedStatus) {
        Issue issue = findIssue(id);
        boolean validNextStep = (issue.getStatus() == IssueStatus.OPEN && requestedStatus == IssueStatus.IN_PROGRESS)
                || (issue.getStatus() == IssueStatus.IN_PROGRESS && requestedStatus == IssueStatus.RESOLVED);
        if (!validNextStep) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Invalid status transition. Allowed order: OPEN -> IN_PROGRESS -> RESOLVED");
        }
        issue.setStatus(requestedStatus);
        issue.setUpdatedAt(Instant.now());
        return toResponse(issueRepository.save(issue));
    }

    private Issue findIssue(String id) {
        return issueRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Issue not found"));
    }

    private void verifyCanView(Issue issue, User user) {
        if (user.getRole() != Role.ADMIN && !issue.getCreatedByEmail().equalsIgnoreCase(user.getEmail())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only view your own issues");
        }
    }

    private IssueResponse toResponse(Issue issue) {
        return new IssueResponse(issue.getId(), issue.getTitle(), issue.getDescription(),
                issue.getCreatedByEmail(), issue.getCreatedByName(), issue.getStatus(),
                issue.getCreatedAt(), issue.getUpdatedAt());
    }
}
