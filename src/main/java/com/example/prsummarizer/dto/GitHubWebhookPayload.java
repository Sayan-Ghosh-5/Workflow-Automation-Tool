package com.example.prsummarizer.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Minimal projection of the GitHub pull_request webhook payload.
 * Only the fields needed for diff fetching and comment posting are mapped;
 * everything else is safely ignored.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record GitHubWebhookPayload(
        String action,

        @JsonProperty("pull_request")
        PullRequest pullRequest,

        Repository repository
) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PullRequest(
            int number,
            String title,

            @JsonProperty("diff_url")
            String diffUrl,

            @JsonProperty("html_url")
            String htmlUrl
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Repository(
            @JsonProperty("full_name")
            String fullName
    ) {}
}
