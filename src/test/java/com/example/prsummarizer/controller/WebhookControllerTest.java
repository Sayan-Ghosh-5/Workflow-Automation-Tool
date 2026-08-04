package com.example.prsummarizer.controller;

import com.example.prsummarizer.config.GitHubConfig.GitHubProperties;
import com.example.prsummarizer.service.WorkflowFacade;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(WebhookController.class)
class WebhookControllerTest {

    private static final String URL = "/api/v1/webhooks/github";
    private static final String SECRET = "test-secret";

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    @MockBean WorkflowFacade workflowFacade;
    @MockBean GitHubProperties gitHubProperties;

    // Minimal valid payload
    private final String openedPayload = """
            {
              "action": "opened",
              "pull_request": { "number": 42, "title": "Test PR", "diff_url": "https://example.com/diff", "html_url": "https://example.com/pr" },
              "repository": { "full_name": "owner/repo" }
            }
            """;

    @BeforeEach
    void setUp() {
        GitHubProperties.Webhook webhook = new GitHubProperties.Webhook();
        webhook.setSecret(SECRET);
        when(gitHubProperties.getWebhook()).thenReturn(webhook);
    }

    private String sign(String payload) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return "sha256=" + HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void validOpenedEvent_returns202() throws Exception {
        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-GitHub-Event", "pull_request")
                        .header("X-Hub-Signature-256", sign(openedPayload))
                        .content(openedPayload))
                .andExpect(status().isAccepted());

        verify(workflowFacade, times(1)).processWebhook(any());
    }

    @Test
    void invalidSignature_returns401() throws Exception {
        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-GitHub-Event", "pull_request")
                        .header("X-Hub-Signature-256", "sha256=deadbeef")
                        .content(openedPayload))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(workflowFacade);
    }

    @Test
    void missingSigHeader_returns401() throws Exception {
        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-GitHub-Event", "pull_request")
                        .content(openedPayload))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(workflowFacade);
    }

    @Test
    void wrongEventType_returns200_noProcessing() throws Exception {
        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-GitHub-Event", "push")
                        .header("X-Hub-Signature-256", sign(openedPayload))
                        .content(openedPayload))
                .andExpect(status().isOk());

        verifyNoInteractions(workflowFacade);
    }

    @Test
    void ignoredAction_returns200_noProcessing() throws Exception {
        String closedPayload = openedPayload.replace("\"opened\"", "\"closed\"");
        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-GitHub-Event", "pull_request")
                        .header("X-Hub-Signature-256", sign(closedPayload))
                        .content(closedPayload))
                .andExpect(status().isOk());

        verifyNoInteractions(workflowFacade);
    }

    @Test
    void synchronizeAction_returns202() throws Exception {
        String syncPayload = openedPayload.replace("\"opened\"", "\"synchronize\"");
        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-GitHub-Event", "pull_request")
                        .header("X-Hub-Signature-256", sign(syncPayload))
                        .content(syncPayload))
                .andExpect(status().isAccepted());

        verify(workflowFacade, times(1)).processWebhook(any());
    }
}
