package com.example.bankrest.util;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.security.SecureRandom;
import java.util.Base64;

public class MaskingUtil {

    /**
     * Маскирует номер карты, оставляя только последние 4 цифры.
     * Пример: 1234567812345678 → **** **** **** 5678
     */
    public static String maskCardNumber(String cardNumber) {
        if (cardNumber == null || cardNumber.length() < 4) {
            return "****";
        }
        String last4 = cardNumber.substring(cardNumber.length() - 4);
        return "**** **** **** " + last4;
    }

    @Component
    @Converter
    public static class CryptoConverter implements AttributeConverter<String, String> {

        private static final String AES = "AES";
        private static final String AES_GCM_NOPADDING = "AES/GCM/NoPadding";
        private static final int IV_LENGTH_BYTES = 12; // рекомендуемое для GCM
        private static final int TAG_LENGTH_BITS = 128;

        private final SecretKeySpec keySpec;
        private final SecureRandom secureRandom = new SecureRandom();

        // Ключ подставляется через env / spring property (Base64)
        public CryptoConverter(@Value("${security.encrypt.key}") String base64Key) {
            if (base64Key == null || base64Key.isBlank()) {
                throw new IllegalStateException("Encryption key is not set (security.encrypt.key).");
            }
            byte[] keyBytes = Base64.getDecoder().decode(base64Key);
            this.keySpec = new SecretKeySpec(keyBytes, AES);
        }

        @Override
        public String convertToDatabaseColumn(String attribute) {
            if (attribute == null) return null;
            try {
                byte[] iv = new byte[IV_LENGTH_BYTES];
                secureRandom.nextBytes(iv);

                Cipher cipher = Cipher.getInstance(AES_GCM_NOPADDING);
                GCMParameterSpec spec = new GCMParameterSpec(TAG_LENGTH_BITS, iv);
                cipher.init(Cipher.ENCRYPT_MODE, keySpec, spec);

                byte[] cipherText = cipher.doFinal(attribute.getBytes("UTF-8"));

                // Сохраняем: IV + ciphertext, всё Base64
                ByteBuffer byteBuffer = ByteBuffer.allocate(iv.length + cipherText.length);
                byteBuffer.put(iv);
                byteBuffer.put(cipherText);
                byte[] cipherMessage = byteBuffer.array();
                return Base64.getEncoder().encodeToString(cipherMessage);
            } catch (Exception e) {
                throw new IllegalStateException("Error encrypting attribute", e);
            }
        }

        @Override
        public String convertToEntityAttribute(String dbData) {
            if (dbData == null) return null;
            try {
                byte[] cipherMessage = Base64.getDecoder().decode(dbData);

                ByteBuffer byteBuffer = ByteBuffer.wrap(cipherMessage);
                byte[] iv = new byte[IV_LENGTH_BYTES];
                byteBuffer.get(iv);

                byte[] cipherText = new byte[byteBuffer.remaining()];
                byteBuffer.get(cipherText);

                Cipher cipher = Cipher.getInstance(AES_GCM_NOPADDING);
                GCMParameterSpec spec = new GCMParameterSpec(TAG_LENGTH_BITS, iv);
                cipher.init(Cipher.DECRYPT_MODE, keySpec, spec);

                byte[] plain = cipher.doFinal(cipherText);
                return new String(plain, "UTF-8");
            } catch (Exception e) {
                throw new IllegalStateException("Error decrypting dbData", e);
            }
        }
    }
}
