
package com.example.securepasswordgenerator.data

data class PasswordSettings(
    val length: Int = 16,
    val useUppercase: Boolean = true,
    val useLowercase: Boolean = true,
    val useNumbers: Boolean = true,
    val useSpecialCharacters: Boolean = true
)
