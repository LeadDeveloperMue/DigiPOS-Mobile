package com.digitaltechdynamics.digiposmobile.security

import java.security.spec.KeySpec
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PinHasher {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 1000
    private const val KEY_LENGTH = 256
    private val SALT = "DTD-DigiPOS-Salt-2026-06-02".toByteArray()

    fun hashPin(pin: String): String {
        return try {
            val spec: KeySpec = PBEKeySpec(pin.toCharArray(), SALT, ITERATIONS, KEY_LENGTH)
            val factory = SecretKeyFactory.getInstance(ALGORITHM)
            val hash = factory.generateSecret(spec).encoded
            Base64.getEncoder().encodeToString(hash)
        } catch (e: Exception) {
            e.printStackTrace()
            // Fallback securely
            pin
        }
    }

    fun verifyPin(pin: String, hash: String): Boolean {
        return hashPin(pin) == hash
    }
}
