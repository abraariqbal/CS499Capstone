package com.example.abraariqbaloption1inventoryapp;

import android.util.Base64;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

// Class for secure password hashing and verification
public final class PasswordHasher {
    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int SALT_LENGTH = 16;
    private static final int HASH_LENGTH = 256;
    public static final int ITERATIONS = 600000;

    // Prevent instantiation of the utility class
    private PasswordHasher() {
    }

    // Generate a secure random salt
    public static String generateSalt() {
        SecureRandom random = new SecureRandom();
        byte[] salt = new byte[SALT_LENGTH];
        random.nextBytes(salt);
        return Base64.encodeToString(salt, Base64.NO_WRAP);
    }

    // Generate password hash using PBKDF2
    public static String hashPassword(String password, String salt, int iterations)
            throws GeneralSecurityException {
        byte[] saltBytes = Base64.decode(salt, Base64.NO_WRAP);

        PBEKeySpec spec = new PBEKeySpec(
                password.toCharArray(),
                saltBytes,
                iterations,
                HASH_LENGTH
        );

        try {
            SecretKeyFactory factory =
                    SecretKeyFactory.getInstance(ALGORITHM);
            byte[] hash = factory.generateSecret(spec).getEncoded();
            return Base64.encodeToString(hash, Base64.NO_WRAP);

        } finally {
            spec.clearPassword();
        }
    }

    // Check entered password against the stored password hash
    public static boolean verifyPassword(String password, String salt, int iterations, String storedHash) {

        try {
            String generatedHash = hashPassword(
                    password,
                    salt,
                    iterations
            );

            byte[] generatedHashBytes =
                    Base64.decode(generatedHash, Base64.NO_WRAP);
            byte[] storedHashBytes =
                    Base64.decode(storedHash, Base64.NO_WRAP);

            return MessageDigest.isEqual(
                    generatedHashBytes,
                    storedHashBytes
            );

        } catch (GeneralSecurityException | IllegalArgumentException e) {
            return false;
        }
    }
}
