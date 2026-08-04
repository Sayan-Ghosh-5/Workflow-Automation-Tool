package com.example.prsummarizer.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.client.RestClient;

@Configuration
public class GitHubConfig {

    @Bean
    @ConfigurationProperties(prefix = "github")
    public GitHubProperties gitHubProperties() {
        return new GitHubProperties();
    }

    @Bean
    public RestClient githubRestClient(GitHubProperties properties) {
        return RestClient.builder()
                .baseUrl(properties.getApi().getBaseUrl())
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + properties.getAuth().getToken())
                // Default accept header for GitHub API v3
                .defaultHeader(HttpHeaders.ACCEPT, "application/vnd.github.v3+json")
                .defaultHeader("X-GitHub-Api-Version", "2022-11-28")
                .build();
    }

    // Records for @ConfigurationProperties binding
    public static class GitHubProperties {
        private Auth auth = new Auth();
        private Webhook webhook = new Webhook();
        private Api api = new Api();

        public Auth getAuth() { return auth; }
        public void setAuth(Auth auth) { this.auth = auth; }
        public Webhook getWebhook() { return webhook; }
        public void setWebhook(Webhook webhook) { this.webhook = webhook; }
        public Api getApi() { return api; }
        public void setApi(Api api) { this.api = api; }

        public static class Auth {
            private String token;
            public String getToken() { return token; }
            public void setToken(String token) { this.token = token; }
        }

        public static class Webhook {
            private String secret;
            public String getSecret() { return secret; }
            public void setSecret(String secret) { this.secret = secret; }
        }

        public static class Api {
            private String baseUrl;
            public String getBaseUrl() { return baseUrl; }
            public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
        }
    }
}
