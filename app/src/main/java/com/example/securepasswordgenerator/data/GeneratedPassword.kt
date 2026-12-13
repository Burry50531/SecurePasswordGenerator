
package com.example.securepasswordgenerator.data

data class GeneratedPassword(
    val value: String,
    val length: Int,
    val strength: PasswordStrength,
    val createdAt: Long = System.currentTimeMillis()
)
