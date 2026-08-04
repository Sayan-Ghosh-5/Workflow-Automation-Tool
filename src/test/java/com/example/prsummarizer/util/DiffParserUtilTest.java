package com.example.prsummarizer.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DiffParserUtilTest {

    private static final String JAVA_DIFF = """
            diff --git a/src/main/java/Foo.java b/src/main/java/Foo.java
            index abc..def 100644
            --- a/src/main/java/Foo.java
            +++ b/src/main/java/Foo.java
            @@ -1,3 +1,4 @@
             public class Foo {
            +    // new line
             }
            """;

    private static final String POM_DIFF = """
            diff --git a/pom.xml b/pom.xml
            index 111..222 100644
            --- a/pom.xml
            +++ b/pom.xml
            @@ -1 +1 @@
            -<version>1.0</version>
            +<version>1.1</version>
            """;

    private static final String LOCK_DIFF = """
            diff --git a/package-lock.json b/package-lock.json
            index 333..444 100644
            --- a/package-lock.json
            +++ b/package-lock.json
            @@ -1 +1 @@
            -{}
            +{"updated":true}
            """;

    private static final String BINARY_DIFF = """
            diff --git a/image.png b/image.png
            Binary files a/image.png and b/image.png differ
            """;

    @Test
    void sanitize_preservesJavaDiff() {
        String result = DiffParserUtil.sanitize(JAVA_DIFF);
        assertThat(result).contains("Foo.java");
    }

    @Test
    void sanitize_stripsPomXml() {
        String combined = POM_DIFF + JAVA_DIFF;
        String result = DiffParserUtil.sanitize(combined);
        assertThat(result).doesNotContain("pom.xml");
        assertThat(result).contains("Foo.java");
    }

    @Test
    void sanitize_stripsPackageLockJson() {
        String result = DiffParserUtil.sanitize(LOCK_DIFF);
        assertThat(result).doesNotContain("package-lock.json");
    }

    @Test
    void sanitize_stripsBinaryFiles() {
        String result = DiffParserUtil.sanitize(BINARY_DIFF);
        assertThat(result).doesNotContain("image.png");
    }

    @Test
    void sanitize_nullInput_returnsEmpty() {
        assertThat(DiffParserUtil.sanitize(null)).isEmpty();
    }

    @Test
    void sanitize_blankInput_returnsEmpty() {
        assertThat(DiffParserUtil.sanitize("   ")).isEmpty();
    }

    @Test
    void truncate_belowLimit_returnsUnchanged() {
        String result = DiffParserUtil.truncate("short diff", 100);
        assertThat(result).isEqualTo("short diff");
    }

    @Test
    void truncate_exceedsLimit_appendsMarker() {
        String longDiff = "a".repeat(200);
        String result = DiffParserUtil.truncate(longDiff, 100);
        assertThat(result).contains(DiffParserUtil.TRUNCATION_MARKER);
        assertThat(result.indexOf(DiffParserUtil.TRUNCATION_MARKER))
                .isLessThanOrEqualTo(100 + DiffParserUtil.TRUNCATION_MARKER.length());
    }

    @Test
    void truncate_cutsAtNewlineBoundary() {
        // Diff with a newline at position 50
        String diff = "a".repeat(49) + "\n" + "b".repeat(100);
        String result = DiffParserUtil.truncate(diff, 60);
        // Should cut at the newline (pos 49), not mid-character
        assertThat(result).startsWith("a".repeat(49));
        assertThat(result).contains(DiffParserUtil.TRUNCATION_MARKER);
    }

    @Test
    void sanitizeAndTruncate_combinedBehavior() {
        String mixed = POM_DIFF + JAVA_DIFF;
        String result = DiffParserUtil.sanitizeAndTruncate(mixed);
        assertThat(result).doesNotContain("pom.xml");
        assertThat(result).contains("Foo.java");
    }
}
