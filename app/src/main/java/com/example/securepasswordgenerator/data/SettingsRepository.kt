
package com.example.securepasswordgenerator.data

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class SettingsRepository(
    private val firestore: FirebaseFirestore =
        FirebaseFirestore.getInstance()
) {

    suspend fun saveSettings(
        userId: String,
        settings: AppSettings
    ) {
        require(userId.isNotBlank()) {
            "Користувач не авторизований"
        }

        require(settings.defaultLength in 8..64) {
            "Некоректна довжина пароля"
        }

        firestore.collection("users")
            .document(userId)
            .collection("settings")
            .document("app")
            .set(
                mapOf(
                    "defaultLength" to settings.defaultLength,
                    "showPassword" to settings.showPassword,
                    "copyAfterGeneration" to settings.copyAfterGeneration
                )
            )
            .await()
    }

    suspend fun getSettings(
        userId: String
    ): AppSettings {
        require(userId.isNotBlank()) {
            "Користувач не авторизований"
        }

        val snapshot = firestore.collection("users")
            .document(userId)
            .collection("settings")
            .document("app")
            .get()
            .await()

        if (!snapshot.exists()) {
            return AppSettings()
        }

        return AppSettings(
            defaultLength =
                (snapshot.getLong("defaultLength") ?: 16L).toInt(),
            showPassword =
                snapshot.getBoolean("showPassword") ?: true,
            copyAfterGeneration =
                snapshot.getBoolean("copyAfterGeneration") ?: false
        )
    }
}
