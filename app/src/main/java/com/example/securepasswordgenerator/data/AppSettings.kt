
package com.example.securepasswordgenerator.data

data class AppSettings(
    val defaultLength: Int = 16,
    val showPassword: Boolean = true,
    val copyAfterGeneration: Boolean = false
)
