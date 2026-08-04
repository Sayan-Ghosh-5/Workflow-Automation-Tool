package com.example.prsummarizer.util;

import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Utility for sanitizing and truncating unified diffs before sending them to an LLM.
 * <p>
 * Sanitization strips out diffs for files that are noisy or irrelevant to code review
 * (lock files, minified bundles, binary blobs, auto-generated code). Truncation ensures
 * the diff fits within the LLM context window with headroom for the prompt and response.
 */
public final class DiffParserUtil {

    private DiffParserUtil() {
        // Utility class — no instantiation
    }

    /**
     * Maximum character count for the diff sent to the LLM.
     * ~25,000 tokens at ~4 chars/token, leaving ample room in a 128k-token context window
     * for the system prompt, user prompt, and generated response.
     */
    static final int DEFAULT_MAX_CHARS = 100_000;

    /** Marker appended when a diff is truncated. */
    static final String TRUNCATION_MARKER =
            "\n\n[... DIFF TRUNCATED — remaining changes omitted to fit context window ...]";

    /**
     * File path patterns to exclude from the sanitized diff.
     * Matched against the path in the {@code diff --git a/path b/path} header line.
     */
    private static final List<Pattern> EXCLUDED_PATTERNS = List.of(
            Pattern.compile("pom\\.xml$"),
            Pattern.compile("package-lock\\.json$"),
            Pattern.compile("yarn\\.lock$"),
            Pattern.compile("Gemfile\\.lock$"),
            Pattern.compile("poetry\\.lock$"),
            Pattern.compile("go\\.sum$"),
            Pattern.compile("Cargo\\.lock$"),
            Pattern.compile("\\.min\\.js$"),
            Pattern.compile("\\.min\\.css$"),
            Pattern.compile("\\.map$"),
            Pattern.compile("\\.g\\.dart$"),
            Pattern.compile("\\.generated\\.")
    );

    /** Prefix GitHub uses in diffs for binary files. */
    private static final String BINARY_FILE_PREFIX = "Binary files";

    /** Regex that matches a unified diff header (start of a new file diff). */
    private static final Pattern DIFF_HEADER = Pattern.compile("^diff --git ");

    /**
     * Sanitizes a raw unified diff by removing file sections that are noisy for code review.
     *
     * @param rawDiff the full unified diff string (may be {@code null})
     * @return sanitized diff with excluded file sections removed, or empty string if input is blank
     */
    public static String sanitize(String rawDiff) {
        if (rawDiff == null || rawDiff.isBlank()) {
            return "";
        }

        List<String> fileSections = splitIntoFileSections(rawDiff);

        return fileSections.stream()
                .filter(section -> !isExcluded(section))
                .collect(Collectors.joining("\n"));
    }

    /**
     * Truncates a diff to fit within the specified character limit.
     *
     * @param diff     the sanitized diff
     * @param maxChars maximum allowed character count
     * @return the truncated diff with a marker if truncation occurred
     */
    public static String truncate(String diff, int maxChars) {
        if (diff == null || diff.isBlank()) {
            return "";
        }
        if (diff.length() <= maxChars) {
            return diff;
        }

        // Cut at the last newline before the limit to avoid splitting a line mid-way
        int cutoff = diff.lastIndexOf('\n', maxChars);
        if (cutoff <= 0) {
            cutoff = maxChars;
        }

        return diff.substring(0, cutoff) + TRUNCATION_MARKER;
    }

    /**
     * Convenience method that sanitizes and then truncates with the default character limit.
     *
     * @param rawDiff the raw unified diff
     * @return a sanitized, truncated diff ready for LLM consumption
     */
    public static String sanitizeAndTruncate(String rawDiff) {
        return truncate(sanitize(rawDiff), DEFAULT_MAX_CHARS);
    }

    // ---- internal helpers ----

    /**
     * Splits a unified diff into per-file sections using the {@code diff --git} header as delimiter.
     */
    private static List<String> splitIntoFileSections(String rawDiff) {
        String[] lines = rawDiff.split("\n");
        var sections = new java.util.ArrayList<String>();
        StringBuilder currentSection = new StringBuilder();

        for (String line : lines) {
            if (DIFF_HEADER.matcher(line).find() && !currentSection.isEmpty()) {
                sections.add(currentSection.toString());
                currentSection = new StringBuilder();
            }
            currentSection.append(line).append("\n");
        }
        if (!currentSection.isEmpty()) {
            sections.add(currentSection.toString());
        }

        return sections;
    }

    /**
     * Determines whether a file diff section should be excluded based on file path patterns
     * or binary file markers.
     */
    private static boolean isExcluded(String section) {
        // Check for binary files
        if (section.contains(BINARY_FILE_PREFIX)) {
            return true;
        }

        // Extract the file path from the diff header (e.g., "diff --git a/foo/bar.java b/foo/bar.java")
        String firstLine = section.lines().findFirst().orElse("");
        return EXCLUDED_PATTERNS.stream()
                .anyMatch(pattern -> pattern.matcher(firstLine).find());
    }
}
