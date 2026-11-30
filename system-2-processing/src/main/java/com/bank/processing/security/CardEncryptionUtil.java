package com.bank.processing.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Protects sensitive card numbers (PANs) at rest using AES-256-GCM and provides
 * deterministic lookup hashes plus masked card display formatting.
 */
@Component
public class CardEncryptionUtil {

    private static final String AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_IV_LENGTH_BYTES = 12;
    private static final int GCM_TAG_LENGTH_BITS = 128;

    private final SecretKey secretKey;
    private final SecureRandom secureRandom = new SecureRandom();

    public CardEncryptionUtil(@Value("${app.security.card-encryption-key}") String rawKey) {
        this.secretKey = deriveAes256Key(rawKey);
    }

    public String encrypt(String cardNumber) {
        try {
            byte[] iv = new byte[GCM_IV_LENGTH_BYTES];
            secureRandom.nextBytes(iv);

            Cipher cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));
            byte[] ciphertext = cipher.doFinal(normalize(cardNumber).getBytes(StandardCharsets.UTF_8));

            ByteBuffer buffer = ByteBuffer.allocate(iv.length + ciphertext.length);
            buffer.put(iv);
            buffer.put(ciphertext);
            return Base64.getEncoder().encodeToString(buffer.array());
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Failed to encrypt card number", ex);
        }
    }

    public String decrypt(String encryptedPayload) {
        try {
            byte[] decoded = Base64.getDecoder().decode(encryptedPayload);
            ByteBuffer buffer = ByteBuffer.wrap(decoded);

            byte[] iv = new byte[GCM_IV_LENGTH_BYTES];
            buffer.get(iv);
            byte[] ciphertext = new byte[buffer.remaining()];
            buffer.get(ciphertext);

            Cipher cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));
            byte[] plaintext = cipher.doFinal(ciphertext);
            return new String(plaintext, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Failed to decrypt card number", ex);
        }
    }

    public String hashForLookup(String cardNumber) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(normalize(cardNumber).getBytes(StandardCharsets.UTF_8));
            return PinHashUtil.toHex(hash);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Failed to hash card number", ex);
        }
    }

    public String mask(String cardNumber) {
        if (cardNumber == null) {
            return "****";
        }
        String normalized = normalize(cardNumber);
        if (normalized.length() <= 8) {
            return "****" + (normalized.length() > 4 ? normalized.substring(normalized.length() - 4) : "");
        }
        String first4 = normalized.substring(0, 4);
        String last4 = normalized.substring(normalized.length() - 4);
        return first4 + " **** **** " + last4;
    }

    public String normalize(String cardNumber) {
        return cardNumber == null ? "" : cardNumber.replaceAll("[\\s-]+", "");
    }

    private SecretKey deriveAes256Key(String rawKey) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] keyBytes = digest.digest(rawKey.getBytes(StandardCharsets.UTF_8));
            return new SecretKeySpec(keyBytes, "AES");
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Failed to derive AES key", ex);
        }
    }
}

