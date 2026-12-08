package com.example.abraariqbaloption1inventoryapp;

import android.util.Base64;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

// Instrumented tests for password hashing and verification
@RunWith(AndroidJUnit4.class)
public class PasswordHasherTest {

    private static final String TEST_PASSWORD = "TestPassword123!";
    private static final int ITERATIONS = PasswordHasher.ITERATIONS;

    // Verify that a valid 16-byte salt is generated
    @Test
    public void testSaltGeneration() {
        String salt = PasswordHasher.generateSalt();

        assertNotNull(salt);
        assertFalse(salt.isEmpty());

        byte[] saltBytes = Base64.decode(salt, Base64.NO_WRAP);

        assertEquals(16, saltBytes.length);
    }

    // Verify that different salts are generated
    @Test
    public void testSaltUniqueness() {
        String firstSalt = PasswordHasher.generateSalt();
        String secondSalt = PasswordHasher.generateSalt();

        assertNotEquals(firstSalt, secondSalt);
    }

    // Verify that passwords are hashed correctly
    @Test
    public void testPasswordHashing() throws Exception {
        String salt = PasswordHasher.generateSalt();

        String hash = PasswordHasher.hashPassword(
                TEST_PASSWORD, salt, ITERATIONS);

        assertNotNull(hash);
        assertFalse(hash.isEmpty());
        assertNotEquals(TEST_PASSWORD, hash);

        byte[] hashBytes = Base64.decode(hash, Base64.NO_WRAP);

        assertEquals(32, hashBytes.length);
    }

    // Verify that different salts produce different hashes
    @Test
    public void testDifferentSaltsProduceDifferentHashes()
            throws Exception {

        String firstSalt = PasswordHasher.generateSalt();
        String secondSalt = PasswordHasher.generateSalt();

        String firstHash = PasswordHasher.hashPassword(
                TEST_PASSWORD, firstSalt, ITERATIONS);

        String secondHash = PasswordHasher.hashPassword(
                TEST_PASSWORD, secondSalt, ITERATIONS);

        assertNotEquals(firstHash, secondHash);
    }

    // Verify that the correct password is accepted
    @Test
    public void testCorrectPasswordVerification() throws Exception {
        String salt = PasswordHasher.generateSalt();

        String hash = PasswordHasher.hashPassword(
                TEST_PASSWORD, salt, ITERATIONS);

        assertTrue(PasswordHasher.verifyPassword(
                TEST_PASSWORD, salt, ITERATIONS, hash));
    }

    // Verify that an incorrect password is rejected
    @Test
    public void testIncorrectPasswordVerification() throws Exception {
        String salt = PasswordHasher.generateSalt();

        String hash = PasswordHasher.hashPassword(
                TEST_PASSWORD, salt, ITERATIONS);

        assertFalse(PasswordHasher.verifyPassword(
                "IncorrectPassword", salt, ITERATIONS, hash));
    }

    // Verify that incorrect salt is rejected
    @Test
    public void testIncorrectSaltVerification() throws Exception {
        String correctSalt = PasswordHasher.generateSalt();
        String incorrectSalt = PasswordHasher.generateSalt();

        String hash = PasswordHasher.hashPassword(
                TEST_PASSWORD, correctSalt, ITERATIONS);

        assertFalse(PasswordHasher.verifyPassword(
                TEST_PASSWORD, incorrectSalt, ITERATIONS, hash));
    }
}
