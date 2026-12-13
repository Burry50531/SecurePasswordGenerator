
package com.example.securepasswordgenerator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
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
    var password by remember { mutableStateOf("") }
    var length by remember { mutableIntStateOf(16) }
    var uppercase by remember { mutableStateOf(true) }
    var lowercase by remember { mutableStateOf(true) }
    var numbers by remember { mutableStateOf(true) }
    var special by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf("") }

    val random = remember { SecureRandom() }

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
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Secure Password Generator",
                style = MaterialTheme.typography.headlineSmall
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = if (password.isEmpty()) "Ваш пароль з'явиться тут"
                       else password,
                style = MaterialTheme.typography.titleLarge
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text("Довжина пароля: $length")

            Slider(
                value = length.toFloat(),
                onValueChange = { length = it.toInt() },
                valueRange = 8f..32f,
                steps = 23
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

            Spacer(modifier = Modifier.height(16.dp))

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
                        val clipboard = androidx.compose.ui.platform.LocalClipboardManager
                        message = "Скопіюйте пароль вручну"
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Копіювати пароль")
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(message)
        }
    }
}
