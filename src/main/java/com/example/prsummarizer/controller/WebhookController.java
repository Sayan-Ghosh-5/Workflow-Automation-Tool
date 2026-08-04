package com.example.prsummarizer.controller;

import com.example.prsummarizer.config.GitHubConfig.GitHubProperties;
import com.example.prsummarizer.dto.GitHubWebhookPayload;
import com.example.prsummarizer.service.WorkflowFacade;
import com.example.prsummarizer.util.HmacValidator;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@RestController
@RequestMapping("/api/v1/webhooks")
public class WebhookController {

    private static final Logger log = LoggerFactory.getLogger(WebhookController.class);
    private static final Set<String> HANDLED_ACTIONS = Set.of("opened", "synchronize");

    private final WorkflowFacade workflowFacade;
    private final GitHubProperties gitHubProperties;
    private final ObjectMapper objectMapper;

    public WebhookController(WorkflowFacade workflowFacade,
                             GitHubProperties gitHubProperties,
                             ObjectMapper objectMapper) {
        this.workflowFacade = workflowFacade;
        this.gitHubProperties = gitHubProperties;
        this.objectMapper = objectMapper;
    }

    @PostMapping("/github")
    public ResponseEntity<Void> handleGitHubWebhook(
            @RequestHeader("X-GitHub-Event") String eventType,
            @RequestHeader(value = "X-Hub-Signature-256", required = false) String signature,
            @RequestBody byte[] rawBody) {

        // 1. Validate HMAC signature
        if (!HmacValidator.isValid(rawBody, signature, gitHubProperties.getWebhook().getSecret())) {
            log.warn("Rejected webhook with invalid HMAC signature");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        // 2. Filter event type — only handle pull_request events
        if (!"pull_request".equals(eventType)) {
            log.debug("Ignoring unsupported event type: {}", eventType);
            return ResponseEntity.ok().build();
        }

        // 3. Deserialize payload
        GitHubWebhookPayload payload;
        try {
            payload = objectMapper.readValue(rawBody, GitHubWebhookPayload.class);
        } catch (Exception e) {
            log.error("Failed to parse webhook payload: {}", e.getMessage());
            return ResponseEntity.badRequest().build();
        }

        // 4. Filter by action
        if (!HANDLED_ACTIONS.contains(payload.action())) {
            log.debug("Ignoring pull_request action: {}", payload.action());
            return ResponseEntity.ok().build();
        }

        // 5. Dispatch async — returns 202 immediately
        workflowFacade.processWebhook(payload);
        return ResponseEntity.accepted().build();
    }
}
