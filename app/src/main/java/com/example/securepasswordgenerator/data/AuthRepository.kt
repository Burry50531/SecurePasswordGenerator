
package com.example.securepasswordgenerator.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.tasks.await

class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {

    val currentUser: FirebaseUser?
        get() = auth.currentUser

    suspend fun register(
        email: String,
        password: String
    ): FirebaseUser {
        require(email.isNotBlank()) {
            "Введіть електронну пошту"
        }
        require(password.length >= 8) {
            "Пароль має містити щонайменше 8 символів"
        }

        return auth.createUserWithEmailAndPassword(
            email.trim(),
            password
        ).await().user
            ?: throw IllegalStateException("Не вдалося створити користувача")
    }

    suspend fun login(
        email: String,
        password: String
    ): FirebaseUser {
        require(email.isNotBlank()) {
            "Введіть електронну пошту"
        }
        require(password.isNotBlank()) {
            "Введіть пароль"
        }

        return auth.signInWithEmailAndPassword(
            email.trim(),
            password
        ).await().user
            ?: throw IllegalStateException("Не вдалося увійти")
    }

    fun logout() {
        auth.signOut()
    }
}
