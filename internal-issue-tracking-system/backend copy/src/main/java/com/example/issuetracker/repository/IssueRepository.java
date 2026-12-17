package com.example.issuetracker.repository;

import com.example.issuetracker.model.Issue;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface IssueRepository extends MongoRepository<Issue, String> {
    List<Issue> findAllByOrderByCreatedAtDesc();
    List<Issue> findByCreatedByEmailOrderByCreatedAtDesc(String createdByEmail);
}
