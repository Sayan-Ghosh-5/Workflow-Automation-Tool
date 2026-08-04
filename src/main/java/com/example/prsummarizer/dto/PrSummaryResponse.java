package com.example.prsummarizer.dto;

import java.util.List;

/**
 * Structured output DTO for the LLM response.
 * Used with Spring AI's {@code .entity(PrSummaryResponse.class)} API
 * to automatically deserialize the model's JSON output into this record.
 */
public record PrSummaryResponse(
        String highLevelSummary,
        List<KeyChange> keyChanges,
        List<String> potentialRisks,
        List<InlineDoc> inlineDocs
) {

    /**
     * Represents a single categorized change in the PR.
     *
     * @param type        one of: Feature, Refactor, Bug Fix, Docs, Chore
     * @param description concise description of the change
     */
    public record KeyChange(String type, String description) {}

    /**
     * A suggested Javadoc or inline comment for a complex modified method.
     *
     * @param methodSignature the fully qualified method signature (e.g., {@code com.example.Foo#bar(int)})
     * @param suggestedJavadoc the recommended documentation text
     */
    public record InlineDoc(String methodSignature, String suggestedJavadoc) {}
}
