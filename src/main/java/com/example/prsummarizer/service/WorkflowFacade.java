package com.example.prsummarizer.service;

import com.example.prsummarizer.config.GitHubConfig.GitHubProperties;
import com.example.prsummarizer.dto.GitHubWebhookPayload;
import com.example.prsummarizer.util.DiffParserUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class WorkflowFacade {

    private static final Logger log = LoggerFactory.getLogger(WorkflowFacade.class);

    private final GitHubService gitHubService;
    private final AiSummarizerService aiSummarizerService;
    private final GitHubProperties gitHubProperties;

    public WorkflowFacade(GitHubService gitHubService,
                          AiSummarizerService aiSummarizerService,
                          GitHubProperties gitHubProperties) {
        this.gitHubService = gitHubService;
        this.aiSummarizerService = aiSummarizerService;
        this.gitHubProperties = gitHubProperties;
    }

    /**
     * Async entry point — called by the controller after returning 202.
     * Failures are caught and logged; they must not propagate back to the HTTP layer.
     */
    @Async
    public void processWebhook(GitHubWebhookPayload payload) {
        String repo = payload.repository().fullName();
        int prNumber = payload.pullRequest().number();
        String prTitle = payload.pullRequest().title();

        log.info("Processing PR #{} on {} ({})", prNumber, repo, payload.action());

        try {
            String rawDiff = gitHubService.fetchDiff(repo, prNumber);
            String cleanDiff = DiffParserUtil.sanitizeAndTruncate(rawDiff);

            if (cleanDiff.isBlank()) {
                log.warn("Diff for PR #{} on {} is empty after sanitization — skipping", prNumber, repo);
                return;
            }

            var summary = aiSummarizerService.summarize(prTitle, cleanDiff);
            String markdown = aiSummarizerService.formatAsMarkdown(summary);
            gitHubService.postComment(repo, prNumber, markdown);

            log.info("Successfully posted summary comment for PR #{} on {}", prNumber, repo);
        } catch (Exception ex) {
            log.error("Failed to process PR #{} on {}: {}", prNumber, repo, ex.getMessage(), ex);
        }
    }
}
