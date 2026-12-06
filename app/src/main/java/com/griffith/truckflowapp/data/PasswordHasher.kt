package com.griffith.truckflowapp.data

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

// This object is for hashing and verifying user passwords.
// I use PBKDF2 with a random salt to protect stored passwords
// against brute-force attacks.
object PasswordHasher {

    private const val SALT_LENGTH_BYTES = 16
    private const val ITERATIONS = 600_000
    private const val KEY_LENGTH = 256
    private const val HASH_ALGORITHM = "PBKDF2WithHmacSHA256"

    // Generates a random salt for each registered user.
    fun generateSalt(): String {
        val salt = ByteArray(SALT_LENGTH_BYTES)

        // I use SecureRandom to generate unpredictable random bytes.
        SecureRandom().nextBytes(salt)

        // Converts the salt into a string for database storage.
        return Base64.encodeToString(salt, Base64.NO_WRAP)
    }

    // Hashes the password using the user's salt.
    fun hash(password: String, salt: String): String {

        // Converts the stored salt back into bytes.
        val saltBytes = Base64.decode(salt, Base64.NO_WRAP)

        // Defines the password, salt, iteration count and hash length.
        val spec = PBEKeySpec(
            password.toCharArray(),
            saltBytes,
            ITERATIONS,
            KEY_LENGTH
        )

        return try {

            // Creates the password hashing factory using PBKDF2.
            val factory = SecretKeyFactory.getInstance(HASH_ALGORITHM)

            // Generates the password hash using the specified parameters.
            val hashBytes = factory.generateSecret(spec).encoded

            // Converts the hash into a string for storage in Room.
            Base64.encodeToString(hashBytes, Base64.NO_WRAP)

        } finally {

            // Clears the password from the specification after hashing.
            spec.clearPassword()
        }
    }

    // Verifies the entered password against the stored password hash.
    fun verify(
        password: String,
        salt: String,
        expectedHash: String
    ): Boolean {

        // I hash the entered password using the user's original salt.
        val actualHash = hash(password, salt)

        // Compares the hashes while reducing timing attack risks.
        return MessageDigest.isEqual(
            Base64.decode(actualHash, Base64.NO_WRAP),
            Base64.decode(expectedHash, Base64.NO_WRAP)
        )
    }
}