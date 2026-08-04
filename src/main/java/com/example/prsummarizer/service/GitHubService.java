package com.example.prsummarizer.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Map;

/**
 * Service for interacting with the GitHub REST API using Spring's RestClient.
 */
@Service
public class GitHubService {

    private static final Logger log = LoggerFactory.getLogger(GitHubService.class);
    
    // Custom media type for fetching unified diffs from GitHub
    private static final String GITHUB_DIFF_MEDIA_TYPE = "application/vnd.github.v3.diff";

    private final RestClient githubRestClient;

    public GitHubService(RestClient githubRestClient) {
        this.githubRestClient = githubRestClient;
    }

    /**
     * Fetches the unified diff for a given pull request.
     *
     * @param repoFullName e.g. "owner/repo"
     * @param prNumber     the PR number
     * @return the raw unified diff string
     */
    public String fetchDiff(String repoFullName, int prNumber) {
        log.debug("Fetching diff for {} PR #{}", repoFullName, prNumber);
        
        return githubRestClient.get()
                .uri("/repos/{repo}/pulls/{number}", repoFullName, prNumber)
                // Override the default accept header to request a diff instead of JSON
                .accept(MediaType.valueOf(GITHUB_DIFF_MEDIA_TYPE))
                .retrieve()
                .body(String.class);
    }

    /**
     * Posts a markdown comment to a given pull request.
     * Note: In the GitHub API, PRs are considered a type of issue, 
     * so we post to the /issues/{number}/comments endpoint.
     *
     * @param repoFullName e.g. "owner/repo"
     * @param prNumber     the PR number
     * @param markdownBody the comment content
     */
    public void postComment(String repoFullName, int prNumber, String markdownBody) {
        log.debug("Posting comment to {} PR #{}", repoFullName, prNumber);
        
        githubRestClient.post()
                .uri("/repos/{repo}/issues/{number}/comments", repoFullName, prNumber)
                .body(Map.of("body", markdownBody))
                .retrieve()
                .toBodilessEntity();
    }
}
