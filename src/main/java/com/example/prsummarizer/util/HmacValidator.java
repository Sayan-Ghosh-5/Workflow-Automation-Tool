package com.example.prsummarizer.util;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Validates GitHub webhook HMAC-SHA256 signatures.
 * <p>
 * GitHub sends an {@code X-Hub-Signature-256} header of the form {@code sha256=<hex-digest>}.
 * This utility recomputes the HMAC over the raw request body and compares it using
 * constant-time comparison to prevent timing-based side-channel attacks.
 */
public final class HmacValidator {

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final String SIGNATURE_PREFIX = "sha256=";

    private HmacValidator() {
        // Utility class — no instantiation
    }

    /**
     * Verifies that the provided GitHub signature header matches the HMAC-SHA256
     * of the given payload computed with the given secret.
     *
     * @param payload         the raw request body bytes
     * @param signatureHeader the value of the {@code X-Hub-Signature-256} header
     * @param secret          the webhook secret configured in the GitHub webhook settings
     * @return {@code true} if the signature is valid, {@code false} otherwise
     */
    public static boolean isValid(byte[] payload, String signatureHeader, String secret) {
        if (payload == null || payload.length == 0) {
            return false;
        }
        if (signatureHeader == null || !signatureHeader.startsWith(SIGNATURE_PREFIX)) {
            return false;
        }
        if (secret == null || secret.isBlank()) {
            return false;
        }

        try {
            String providedHex = signatureHeader.substring(SIGNATURE_PREFIX.length());
            byte[] providedSignature = HexFormat.of().parseHex(providedHex);

            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            SecretKeySpec keySpec = new SecretKeySpec(
                    secret.getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM
            );
            mac.init(keySpec);
            byte[] computedSignature = mac.doFinal(payload);

            // Constant-time comparison to prevent timing attacks
            return MessageDigest.isEqual(computedSignature, providedSignature);
        } catch (NoSuchAlgorithmException | InvalidKeyException | IllegalArgumentException e) {
            // IllegalArgumentException covers malformed hex in the signature header
            return false;
        }
    }
}
