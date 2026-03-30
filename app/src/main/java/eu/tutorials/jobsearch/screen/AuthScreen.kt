package eu.tutorials.jobsearch.screen // Update with your actual package

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    // Updated callback to pass back the new fields
    onAuthAction: (email: String, password: String, userName: String, domain: String, isLogin: Boolean) -> Unit
) {
    // Shared States
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isLogin by remember { mutableStateOf(true) }

    // Sign-Up Specific States
    var userName by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    // Dropdown States
    var expanded by remember { mutableStateOf(false) }
    var selectedDomain by remember { mutableStateOf("") }
    val domains = listOf(
        "Software & Tech",
        "Finance & Banking",
        "Healthcare",
        "Marketing & Sales",
        "Others"
    )

    // Using verticalScroll so the screen doesn't get cut off on smaller phones
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "JobPulse",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = if (isLogin) "Welcome back" else "Create your account",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(32.dp))

        // --- SIGN UP ONLY FIELDS (Top) ---
        if (!isLogin) {
            OutlinedTextField(
                value = userName,
                onValueChange = { userName = it },
                label = { Text("User Name (No spaces)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        // --- SHARED FIELDS ---
        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(16.dp))

        // --- SIGN UP ONLY FIELDS (Bottom) ---
        if (!isLogin) {
            OutlinedTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it },
                label = { Text("Confirm Password") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                isError = password.isNotEmpty() && confirmPassword.isNotEmpty() && password != confirmPassword
            )
            if (password.isNotEmpty() && confirmPassword.isNotEmpty() && password != confirmPassword) {
                Text(
                    text = "Passwords do not match",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.align(Alignment.Start)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))

            // Domain Dropdown
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded }
            ) {
                OutlinedTextField(
                    value = selectedDomain,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Industry / Domain") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    domains.forEach { domain ->
                        DropdownMenuItem(
                            text = { Text(domain) },
                            onClick = {
                                selectedDomain = domain
                                expanded = false
                            }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        } else {
            // Extra spacing for login screen to keep button position balanced
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Primary Action Button
        Button(
            onClick = {
                // We pass the new fields up to the MainActivity
                onAuthAction(email, password, userName, selectedDomain, isLogin)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            // Basic validation: Disable button if passwords don't match during signup
            enabled = isLogin || (password == confirmPassword && password.isNotEmpty())
        ) {
            Text(if (isLogin) "Login" else "Sign Up", fontSize = 16.sp)
        }

        Spacer(modifier = Modifier.height(16.dp))

        TextButton(onClick = {
            isLogin = !isLogin
            // Clear passwords when switching modes
            password = ""
            confirmPassword = ""
        }) {
            Text(
                text = if (isLogin) "Don't have an account? Sign Up"
                else "Already have an account? Login"
            )
        }
    }
}