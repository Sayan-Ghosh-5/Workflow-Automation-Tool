package com.example.prsummarizer.util;

import org.junit.jupiter.api.Test;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import static org.assertj.core.api.Assertions.assertThat;

class HmacValidatorTest {

    private static final String SECRET = "test-webhook-secret";
    private static final String PAYLOAD = "{\"action\":\"opened\"}";

    private String computeSignature(String payload, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] hash = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
        return "sha256=" + HexFormat.of().formatHex(hash);
    }

    @Test
    void isValid_correctSignature_returnsTrue() throws Exception {
        String header = computeSignature(PAYLOAD, SECRET);
        boolean result = HmacValidator.isValid(PAYLOAD.getBytes(StandardCharsets.UTF_8), header, SECRET);
        assertThat(result).isTrue();
    }

    @Test
    void isValid_wrongSecret_returnsFalse() throws Exception {
        String header = computeSignature(PAYLOAD, "wrong-secret");
        boolean result = HmacValidator.isValid(PAYLOAD.getBytes(StandardCharsets.UTF_8), header, SECRET);
        assertThat(result).isFalse();
    }

    @Test
    void isValid_tamperedPayload_returnsFalse() throws Exception {
        String header = computeSignature(PAYLOAD, SECRET);
        byte[] tampered = "{\"action\":\"closed\"}".getBytes(StandardCharsets.UTF_8);
        assertThat(HmacValidator.isValid(tampered, header, SECRET)).isFalse();
    }

    @Test
    void isValid_nullSignatureHeader_returnsFalse() {
        assertThat(HmacValidator.isValid(PAYLOAD.getBytes(StandardCharsets.UTF_8), null, SECRET)).isFalse();
    }

    @Test
    void isValid_missingPrefix_returnsFalse() {
        assertThat(HmacValidator.isValid(PAYLOAD.getBytes(StandardCharsets.UTF_8), "abc123", SECRET)).isFalse();
    }

    @Test
    void isValid_malformedHex_returnsFalse() {
        assertThat(HmacValidator.isValid(PAYLOAD.getBytes(StandardCharsets.UTF_8), "sha256=ZZZZ", SECRET)).isFalse();
    }

    @Test
    void isValid_nullPayload_returnsFalse() {
        assertThat(HmacValidator.isValid(null, "sha256=abc", SECRET)).isFalse();
    }

    @Test
    void isValid_emptyPayload_returnsFalse() {
        assertThat(HmacValidator.isValid(new byte[0], "sha256=abc", SECRET)).isFalse();
    }

    @Test
    void isValid_blankSecret_returnsFalse() {
        assertThat(HmacValidator.isValid(PAYLOAD.getBytes(StandardCharsets.UTF_8), "sha256=abc", "  ")).isFalse();
    }
}
