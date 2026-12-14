
package com.example.securepasswordgenerator

import android.os.Bundle
import android.widget.Toast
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.securepasswordgenerator.data.AppSettings
import com.example.securepasswordgenerator.data.AuthRepository
import com.example.securepasswordgenerator.data.SettingsRepository
import com.google.firebase.auth.FirebaseAuthException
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

private fun getAuthErrorMessage(
    exception: Exception,
    registration: Boolean = false
): String {
    val errorCode = (exception as? FirebaseAuthException)?.errorCode

    return when (errorCode) {
        "ERROR_INVALID_EMAIL" ->
            "Введено некоректну електронну пошту"

        "ERROR_INVALID_CREDENTIAL",
        "ERROR_WRONG_PASSWORD",
        "ERROR_USER_NOT_FOUND" ->
            "Неправильна електронна пошта або пароль"

        "ERROR_USER_DISABLED" ->
            "Цей обліковий запис заблоковано"

        "ERROR_TOO_MANY_REQUESTS" ->
            "Забагато спроб. Спробуйте пізніше"

        "ERROR_NETWORK_REQUEST_FAILED" ->
            "Помилка мережі. Перевірте Інтернет"

        "ERROR_EMAIL_ALREADY_IN_USE" ->
            "Ця електронна пошта вже зареєстрована"

        "ERROR_WEAK_PASSWORD" ->
            "Пароль занадто слабкий"

        else -> {
            val details = exception.localizedMessage
                ?.takeIf { it.isNotBlank() }

            if (registration) {
                "Помилка реєстрації: ${details ?: "перевірте введені дані"}"
            } else {
                "Помилка входу: ${details ?: "перевірте введені дані та Інтернет"}"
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
    val context = LocalContext.current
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
    var isError by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }

    fun showMessage(text: String, error: Boolean = false) {
        message = text
        isError = error
    }

    fun generatePassword() {
        val chars = buildString {
            if (uppercase) append("ABCDEFGHIJKLMNOPQRSTUVWXYZ")
            if (lowercase) append("abcdefghijklmnopqrstuvwxyz")
            if (numbers) append("0123456789")
            if (special) append("!@#$%^&*()-_=+?")
        }

        if (chars.isEmpty()) {
            password = ""
            showMessage("Оберіть хоча б один тип символів", true)
            return
        }

        password = buildString {
            repeat(length) {
                append(chars[random.nextInt(chars.length)])
            }
        }

        showMessage("Пароль успішно створено")

        if (copyAfterGeneration) {
            clipboard.setText(AnnotatedString(password))
            showMessage("Пароль створено та скопійовано")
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

                showMessage("Налаштування завантажено")
            } catch (e: Exception) {
                showMessage(
                    "Помилка завантаження налаштувань: ${e.localizedMessage ?: "невідома помилка"}",
                    true
                )
            } finally {
                isLoading = false
            }
        }
    }

    fun saveSettings() {
        val user = authRepository.currentUser

        if (user == null) {
            showMessage("Увійдіть, щоб зберегти налаштування", true)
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
                showMessage("Налаштування збережено у Firebase")
            } catch (e: Exception) {
                showMessage(
                    "Помилка збереження: ${e.localizedMessage ?: "невідома помилка"}",
                    true
                )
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
                Checkbox(
                    copyAfterGeneration,
                    { copyAfterGeneration = it }
                )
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
                        showMessage("Пароль скопійовано")
                    } else {
                        showMessage("Спочатку згенеруйте пароль", true)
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

            // Видиме повідомлення над полями Firebase
            if (message.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isError) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        }
                    )
                ) {
                    Text(
                        text = message,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        color = if (isError) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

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
                        accountPassword = ""
                        showMessage("Ви вийшли з облікового запису")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isLoading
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
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = accountPassword,
                    onValueChange = { accountPassword = it },
                    label = { Text("Пароль облікового запису") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = {
                        Toast.makeText(
                            context,
                            "Кнопку Увійти натиснуто",
                            Toast.LENGTH_SHORT
                        ).show()

                        if (email.isBlank() || accountPassword.isBlank()) {
                            showMessage(
                                "Введіть електронну пошту та пароль",
                                true
                            )
                            return@Button
                        }

                        scope.launch {
                            isLoading = true
                            showMessage("Перевірка даних...")

                            try {
                                val user = authRepository.login(
                                    email.trim(),
                                    accountPassword
                                )

                                isSignedIn = true
                                accountPassword = ""

                                showMessage("Вхід успішний")
                                loadSettings(user.uid)

                            } catch (e: Exception) {
                                showMessage(
                                    getAuthErrorMessage(e),
                                    true
                                )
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
                        if (email.isBlank() || accountPassword.isBlank()) {
                            showMessage(
                                "Введіть електронну пошту та пароль",
                                true
                            )
                            return@OutlinedButton
                        }

                        scope.launch {
                            isLoading = true
                            showMessage("Виконується реєстрація...")

                            try {
                                val user = authRepository.register(
                                    email.trim(),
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

                                showMessage("Реєстрація успішна")

                            } catch (e: Exception) {
                                showMessage(
                                    getAuthErrorMessage(
                                        e,
                                        registration = true
                                    ),
                                    true
                                )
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
                Spacer(modifier = Modifier.height(12.dp))
                CircularProgressIndicator()
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
