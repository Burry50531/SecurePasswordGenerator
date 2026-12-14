
package com.example.securepasswordgenerator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.securepasswordgenerator.data.AppSettings
import com.example.securepasswordgenerator.data.AuthRepository
import com.example.securepasswordgenerator.data.SettingsRepository
import kotlinx.coroutines.launch
import java.security.SecureRandom

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                PasswordGeneratorScreen()
            }
        }
    }
}

@Composable
fun PasswordGeneratorScreen() {
    val authRepository = remember { AuthRepository() }
    val settingsRepository = remember { SettingsRepository() }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val random = remember { SecureRandom() }

    var password by remember { mutableStateOf("") }
    var length by remember { mutableIntStateOf(16) }

    var uppercase by remember { mutableStateOf(true) }
    var lowercase by remember { mutableStateOf(true) }
    var numbers by remember { mutableStateOf(true) }
    var special by remember { mutableStateOf(true) }

    var showPassword by remember { mutableStateOf(true) }
    var copyAfterGeneration by remember { mutableStateOf(false) }

    var email by remember { mutableStateOf("") }
    var accountPassword by remember { mutableStateOf("") }
    var isSignedIn by remember {
        mutableStateOf(authRepository.currentUser != null)
    }

    var message by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    fun generatePassword() {
        val chars = buildString {
            if (uppercase) append("ABCDEFGHIJKLMNOPQRSTUVWXYZ")
            if (lowercase) append("abcdefghijklmnopqrstuvwxyz")
            if (numbers) append("0123456789")
            if (special) append("!@#$%^&*()-_=+?")
        }

        if (chars.isEmpty()) {
            message = "Оберіть хоча б один тип символів"
            password = ""
            return
        }

        password = buildString {
            repeat(length) {
                append(chars[random.nextInt(chars.length)])
            }
        }

        message = "Пароль успішно створено"

        if (copyAfterGeneration) {
            clipboard.setText(AnnotatedString(password))
            message = "Пароль створено та скопійовано"
        }
    }

    fun loadSettings(userId: String) {
        scope.launch {
            isLoading = true
            try {
                val settings = settingsRepository.getSettings(userId)

                length = settings.defaultLength.coerceIn(8, 64)
                showPassword = settings.showPassword
                copyAfterGeneration = settings.copyAfterGeneration

                message = "Налаштування завантажено"
            } catch (e: Exception) {
                message = "Помилка завантаження: ${e.localizedMessage}"
            } finally {
                isLoading = false
            }
        }
    }

    fun saveSettings() {
        val user = authRepository.currentUser

        if (user == null) {
            message = "Увійдіть, щоб зберегти налаштування"
            return
        }

        scope.launch {
            isLoading = true
            try {
                val settings = AppSettings(
                    defaultLength = length,
                    showPassword = showPassword,
                    copyAfterGeneration = copyAfterGeneration
                )

                settingsRepository.saveSettings(user.uid, settings)
                message = "Налаштування збережено у Firebase"
            } catch (e: Exception) {
                message = "Помилка збереження: ${e.localizedMessage}"
            } finally {
                isLoading = false
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Secure Password Generator",
                style = MaterialTheme.typography.headlineSmall
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = if (password.isEmpty()) {
                    "Ваш пароль з'явиться тут"
                } else if (showPassword) {
                    password
                } else {
                    "•".repeat(password.length)
                },
                style = MaterialTheme.typography.titleLarge
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text("Довжина пароля: $length")

            Slider(
                value = length.toFloat(),
                onValueChange = { length = it.toInt() },
                valueRange = 8f..64f,
                steps = 55
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(uppercase, { uppercase = it })
                Text("Великі літери")
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(lowercase, { lowercase = it })
                Text("Малі літери")
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(numbers, { numbers = it })
                Text("Цифри")
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(special, { special = it })
                Text("Спеціальні символи")
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(showPassword, { showPassword = it })
                Text("Показувати пароль")
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(copyAfterGeneration, {
                    copyAfterGeneration = it
                })
                Text("Копіювати після генерації")
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = { generatePassword() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Згенерувати пароль")
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = {
                    if (password.isNotEmpty()) {
                        clipboard.setText(AnnotatedString(password))
                        message = "Пароль скопійовано"
                    } else {
                        message = "Спочатку згенеруйте пароль"
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Копіювати пароль")
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 20.dp)
            )

            Text(
                text = "Обліковий запис Firebase",
                style = MaterialTheme.typography.titleLarge
            )

            if (isSignedIn) {
                Text(
                    text = "Ви увійшли як: ${authRepository.currentUser?.email}"
                )

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = { saveSettings() },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isLoading
                ) {
                    Text("Зберегти налаштування у хмарі")
                }

                OutlinedButton(
                    onClick = {
                        authRepository.logout()
                        isSignedIn = false
                        message = "Ви вийшли з облікового запису"
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Вийти")
                }
            } else {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Електронна пошта") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = accountPassword,
                    onValueChange = { accountPassword = it },
                    label = { Text("Пароль облікового запису") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = {
                        scope.launch {
                            isLoading = true
                            try {
                                val user = authRepository.login(
                                    email,
                                    accountPassword
                                )
                                isSignedIn = true
                                accountPassword = ""
                                loadSettings(user.uid)
                                message = "Вхід успішний"
                            } catch (e: Exception) {
                                message = "Помилка входу: ${e.localizedMessage}"
                            } finally {
                                isLoading = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isLoading
                ) {
                    Text("Увійти")
                }

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            isLoading = true
                            try {
                                val user = authRepository.register(
                                    email,
                                    accountPassword
                                )
                                isSignedIn = true
                                accountPassword = ""
                                settingsRepository.saveSettings(
                                    user.uid,
                                    AppSettings(
                                        defaultLength = length,
                                        showPassword = showPassword,
                                        copyAfterGeneration = copyAfterGeneration
                                    )
                                )
                                message = "Реєстрація успішна"
                            } catch (e: Exception) {
                                message = "Помилка реєстрації: ${e.localizedMessage}"
                            } finally {
                                isLoading = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isLoading
                ) {
                    Text("Зареєструватися")
                }
            }

            if (isLoading) {
                CircularProgressIndicator()
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(message)
        }
    }
}
