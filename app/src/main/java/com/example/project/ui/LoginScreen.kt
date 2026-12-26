package com.example.project.ui

import android.util.Patterns
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.project.R
import com.example.project.model.AccountRole
import com.example.project.ui.components.EcomOrange
import com.example.project.ui.components.EcomOrangeLight
import com.example.project.viewModel.AccountViewModel

private const val REGISTER_SUCCESS_MESSAGE = "Registration successful"
private const val VENDOR_REGISTER_SUCCESS_PREFIX = "Vendor registration submitted"
private val SuccessGreen = Color(0xFF2E9E47)

/**
 * Authentication screen supporting Login and Registration for both Buyers (`USER`) and
 * Sellers (`VENDOR`, with shop name & address fields), role-based navigation after sign-in,
 * and quick-fill demo credential buttons.
 */
@Composable
fun LoginScreen(
    accountViewModel: AccountViewModel,
    onBackClick: () -> Unit,
    onLoginSuccessUser: () -> Unit,
    onLoginSuccessVendor: () -> Unit = onLoginSuccessUser,
    onLoginSuccessAdmin: () -> Unit
) {
    val isLoading by accountViewModel.isLoading.collectAsState()
    val vmMessage by accountViewModel.message.collectAsState()
    val focusManager = LocalFocusManager.current

    var isLoginTab by rememberSaveable { mutableStateOf(true) }
    var registerAsVendor by rememberSaveable { mutableStateOf(false) }

    // Login fields
    var loginId by rememberSaveable { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }

    // Register fields
    var regFullName by rememberSaveable { mutableStateOf("") }
    var regUsername by rememberSaveable { mutableStateOf("") }
    var regEmail by rememberSaveable { mutableStateOf("") }
    var regPhone by rememberSaveable { mutableStateOf("") }
    var regShopName by rememberSaveable { mutableStateOf("") }
    var regShopAddress by rememberSaveable { mutableStateOf("") }
    var regPassword by remember { mutableStateOf("") }
    var regConfirmPassword by remember { mutableStateOf("") }

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var awaitingRegister by remember { mutableStateOf(false) }
    var awaitingLogin by remember { mutableStateOf(false) }

    LaunchedEffect(vmMessage, isLoading) {
        if (isLoading || vmMessage.isBlank()) return@LaunchedEffect

        if (awaitingRegister) {
            awaitingRegister = false
            if (vmMessage == REGISTER_SUCCESS_MESSAGE || vmMessage.startsWith(VENDOR_REGISTER_SUCCESS_PREFIX)) {
                successMessage = if (vmMessage.startsWith(VENDOR_REGISTER_SUCCESS_PREFIX)) {
                    vmMessage
                } else {
                    "Account created! Please log in."
                }
                errorMessage = null
                loginId = regUsername.trim()
                loginPassword = ""
                regFullName = ""
                regUsername = ""
                regEmail = ""
                regPhone = ""
                regShopName = ""
                regShopAddress = ""
                regPassword = ""
                regConfirmPassword = ""
                isLoginTab = true
            } else {
                errorMessage = vmMessage
            }
            accountViewModel.clearMessage()
        } else if (awaitingLogin && vmMessage.startsWith("Login error")) {
            awaitingLogin = false
            errorMessage = vmMessage
            accountViewModel.clearMessage()
        }
    }

    fun switchTab(toLogin: Boolean) {
        isLoginTab = toLogin
        errorMessage = null
        successMessage = null
    }

    /** Validates login fields and routes authenticated accounts to Admin, Vendor, or Buyer flows. */
    fun submitLogin() {
        focusManager.clearFocus()
        val id = loginId.trim()
        errorMessage = when {
            id.isEmpty() -> "Please enter your username or email"
            id.contains("@") && !Patterns.EMAIL_ADDRESS.matcher(id).matches() -> "Invalid email format"
            loginPassword.isEmpty() -> "Please enter your password"
            loginPassword.length < 8 -> "Password must be at least 8 characters"
            else -> null
        }
        if (errorMessage != null) return

        successMessage = null
        awaitingLogin = true
        accountViewModel.clearMessage()
        accountViewModel.login(id, loginPassword) { account ->
            awaitingLogin = false
            if (account != null) {
                errorMessage = null
                when (account.role) {
                    AccountRole.ADMIN -> onLoginSuccessAdmin()
                    AccountRole.VENDOR -> onLoginSuccessVendor()
                    else -> onLoginSuccessUser()
                }
            } else if (!accountViewModel.message.value.startsWith("Login error")) {
                errorMessage = "Incorrect username or password!"
            } else {
                errorMessage = accountViewModel.message.value.removePrefix("Login error: ")
            }
        }
    }

    /** Validates registration fields and creates either a standard buyer account or a PENDING vendor shop. */
    fun submitRegister() {
        focusManager.clearFocus()
        val fullName = regFullName.trim()
        val username = regUsername.trim()
        val email = regEmail.trim()
        val phone = regPhone.trim()
        val shopName = regShopName.trim()

        errorMessage = when {
            fullName.isEmpty() -> "Please enter your full name"
            username.length < 3 -> "Username must be at least 3 characters"
            username.contains(" ") -> "Username must not contain spaces"
            email.isEmpty() -> "Please enter your email"
            !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> "Invalid email format"
            registerAsVendor && shopName.length < 3 -> "Shop name must be at least 3 characters"
            phone.isNotEmpty() && !phone.matches(Regex("^0\\d{9,10}$")) ->
                "Phone number must start with 0 and have 10-11 digits"
            regPassword.length < 8 -> "Password must be at least 8 characters"
            regPassword != regConfirmPassword -> "Passwords do not match"
            else -> null
        }
        if (errorMessage != null) return

        successMessage = null
        awaitingRegister = true
        accountViewModel.clearMessage()
        if (registerAsVendor) {
            accountViewModel.registerVendor(
                username = username,
                email = email,
                password = regPassword,
                fullName = fullName,
                shopName = shopName,
                phone = phone,
                address = regShopAddress.trim()
            )
        } else {
            accountViewModel.register(
                username = username,
                email = email,
                password = regPassword,
                fullName = fullName,
                phone = phone
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .background(Brush.verticalGradient(listOf(EcomOrange, EcomOrangeLight)))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(18.dp),
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(68.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "L",
                            color = EcomOrange,
                            fontSize = 38.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isLoginTab) "Welcome back! Log in to continue"
                    else if (registerAsVendor) "Register your Vendor shop (requires Admin approval)"
                    else "Create a Buyer account to start shopping",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 13.sp
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(4.dp)
                    ) {
                        listOf("Log In" to true, "Sign Up" to false).forEach { (label, loginTab) ->
                            val selected = isLoginTab == loginTab
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.surface else Color.Transparent)
                                    .clickable(enabled = !isLoading) { switchTab(loginTab) }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) EcomOrange else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (isLoginTab) {
                        AuthTextField(
                            value = loginId,
                            onValueChange = { loginId = it; errorMessage = null },
                            label = "Username or Email",
                            icon = Icons.Default.Person,
                            enabled = !isLoading
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        AuthTextField(
                            value = loginPassword,
                            onValueChange = { loginPassword = it; errorMessage = null },
                            label = "Password",
                            icon = Icons.Default.Lock,
                            enabled = !isLoading,
                            keyboardType = KeyboardType.Password,
                            isPassword = true,
                            imeAction = ImeAction.Done,
                            onImeDone = { submitLogin() }
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = !registerAsVendor,
                                onClick = { registerAsVendor = false; errorMessage = null },
                                label = { Text("Buyer Account") },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = registerAsVendor,
                                onClick = { registerAsVendor = true; errorMessage = null },
                                label = { Text("Vendor Shop") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        AuthTextField(
                            value = regFullName,
                            onValueChange = { regFullName = it; errorMessage = null },
                            label = "Full name",
                            icon = Icons.Default.Badge,
                            enabled = !isLoading
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        AuthTextField(
                            value = regUsername,
                            onValueChange = { regUsername = it; errorMessage = null },
                            label = "Username",
                            icon = Icons.Default.AccountCircle,
                            enabled = !isLoading
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        AuthTextField(
                            value = regEmail,
                            onValueChange = { regEmail = it; errorMessage = null },
                            label = "Email",
                            icon = Icons.Default.Email,
                            enabled = !isLoading,
                            keyboardType = KeyboardType.Email
                        )
                        if (registerAsVendor) {
                            Spacer(modifier = Modifier.height(10.dp))
                            AuthTextField(
                                value = regShopName,
                                onValueChange = { regShopName = it; errorMessage = null },
                                label = "Shop Name",
                                icon = Icons.Default.Storefront,
                                enabled = !isLoading
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            AuthTextField(
                                value = regShopAddress,
                                onValueChange = { regShopAddress = it },
                                label = "Shop Address (optional)",
                                icon = Icons.Default.LocationOn,
                                enabled = !isLoading
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        AuthTextField(
                            value = regPhone,
                            onValueChange = { input ->
                                regPhone = input.filter { it.isDigit() }.take(11)
                                errorMessage = null
                            },
                            label = "Phone (optional)",
                            icon = Icons.Default.Phone,
                            enabled = !isLoading,
                            keyboardType = KeyboardType.Phone
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        AuthTextField(
                            value = regPassword,
                            onValueChange = { regPassword = it; errorMessage = null },
                            label = "Password (at least 8 characters)",
                            icon = Icons.Default.Lock,
                            enabled = !isLoading,
                            keyboardType = KeyboardType.Password,
                            isPassword = true
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        AuthTextField(
                            value = regConfirmPassword,
                            onValueChange = { regConfirmPassword = it; errorMessage = null },
                            label = "Confirm password",
                            icon = Icons.Default.Lock,
                            enabled = !isLoading,
                            keyboardType = KeyboardType.Password,
                            isPassword = true,
                            imeAction = ImeAction.Done,
                            onImeDone = { submitRegister() }
                        )
                    }

                    errorMessage?.let { message ->
                        Spacer(modifier = Modifier.height(10.dp))
                        StatusMessage(
                            text = message,
                            color = MaterialTheme.colorScheme.error,
                            icon = Icons.Default.ErrorOutline
                        )
                    }

                    successMessage?.let { message ->
                        Spacer(modifier = Modifier.height(10.dp))
                        StatusMessage(
                            text = message,
                            color = SuccessGreen,
                            icon = Icons.Default.CheckCircle
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = { if (isLoginTab) submitLogin() else submitRegister() },
                        enabled = !isLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = EcomOrange),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Text(
                                text = if (isLoginTab) "LOG IN"
                                else if (registerAsVendor) "REGISTER VENDOR"
                                else "CREATE ACCOUNT",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (isLoginTab) {
                        Spacer(modifier = Modifier.height(18.dp))
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Quick fill demo accounts (SQLite):",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    loginId = "user"
                                    loginPassword = "user1234"
                                    errorMessage = null
                                },
                                enabled = !isLoading,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Buyer", color = EcomOrange, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    loginId = "vendor"
                                    loginPassword = "vendor123"
                                    errorMessage = null
                                },
                                enabled = !isLoading,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Vendor", color = EcomOrange, fontSize = 12.sp)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    loginId = "vendor_pending"
                                    loginPassword = "vendor123"
                                    errorMessage = null
                                },
                                enabled = !isLoading,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Pending Shop", color = EcomOrange, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    loginId = "admin"
                                    loginPassword = "admin123"
                                    errorMessage = null
                                },
                                enabled = !isLoading,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Admin", color = EcomOrange, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = if (isLoginTab) "Don't have an account? " else "Already have an account? ",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp
                )
                Text(
                    text = if (isLoginTab) "Sign up" else "Log in",
                    color = EcomOrange,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(enabled = !isLoading) { switchTab(!isLoginTab) }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun AuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false,
    imeAction: ImeAction = ImeAction.Next,
    onImeDone: () -> Unit = {}
) {
    var passwordVisible by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        leadingIcon = { Icon(imageVector = icon, contentDescription = null) },
        trailingIcon = if (isPassword) {
            {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Default.VisibilityOff
                        else Icons.Default.Visibility,
                        contentDescription = if (passwordVisible) "Hide password" else "Show password"
                    )
                }
            }
        } else {
            null
        },
        visualTransformation = if (isPassword && !passwordVisible) {
            PasswordVisualTransformation()
        } else {
            VisualTransformation.None
        },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { onImeDone() }),
        singleLine = true,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = EcomOrange,
            focusedLabelColor = EcomOrange,
            focusedLeadingIconColor = EcomOrange,
            cursorColor = EcomOrange
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun StatusMessage(text: String, color: Color, icon: ImageVector) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.08f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = text, color = color, fontSize = 13.sp)
    }
}
