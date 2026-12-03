package com.lexora.app.feature.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lexora.app.BuildConfig
import com.lexora.app.core.auth.AuthState
import com.lexora.app.core.auth.MfaChallenge
import com.lexora.app.core.designsystem.LocalLexoraColors
import com.lexora.app.core.designsystem.Spacing
import com.lexora.app.core.ui.GlassCard
import com.lexora.app.core.ui.LexoraMark
import com.lexora.app.core.ui.LexoraTextField
import com.lexora.app.core.ui.PrimaryButton
import com.lexora.app.core.ui.SecondaryButton
import com.lexora.app.core.util.TemplateParser

@Composable
fun AuthFlow(
    viewModel: AuthViewModel,
    authState: AuthState,
    onCycleTheme: () -> Unit,
    dark: Boolean,
) {
    var mode by rememberSaveable { mutableStateOf("signin") }

    when (mode) {
        "register" -> RegisterScreen(
            viewModel = viewModel,
            onSignIn = { mode = "signin"; viewModel.clearError() },
            onCycleTheme = onCycleTheme,
        )

        else -> SignInScreen(
            viewModel = viewModel,
            onRegister = { mode = "register"; viewModel.clearError() },
            onCycleTheme = onCycleTheme,
        )
    }
}

@Composable
private fun AuthPage(
    title: String,
    subtitle: String,
    onCycleTheme: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
    ) {
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(Spacing.md),
        ) {
            TextButton(onClick = onCycleTheme) {
                Text("Theme", style = MaterialTheme.typography.labelMedium)
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.xl, vertical = 56.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            LexoraMark(size = 56.dp)
            Spacer(Modifier.height(Spacing.md))
            Text(
                text = "Lexora",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Your prompt workspace.",
                style = MaterialTheme.typography.bodySmall,
                color = LocalLexoraColors.current.mutedForeground,
            )
            Spacer(Modifier.height(Spacing.xl))

            GlassCard(Modifier.widthIn(max = 420.dp).fillMaxWidth()) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalLexoraColors.current.mutedForeground,
                )
                Spacer(Modifier.height(Spacing.lg))
                content()
            }
        }
    }
}

@Composable
private fun InlineError(message: String) {
    val colors = LocalLexoraColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = Spacing.sm),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = Icons.Filled.ErrorOutline,
            contentDescription = null,
            tint = colors.destructive,
            modifier = Modifier.padding(top = 2.dp, end = 6.dp).height(16.dp),
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = colors.destructive,
        )
    }
}

@Composable
private fun GoogleRow() {
    val colors = LocalLexoraColors.current
    SecondaryButton(
        text = "Continue with Google",
        onClick = {},
        enabled = false,
        modifier = Modifier.fillMaxWidth(),
    )
    if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isBlank()) {
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Google sign-in isn't configured in this build. Use email and password.",
            style = MaterialTheme.typography.labelSmall,
            color = colors.mutedForeground,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    Spacer(Modifier.height(Spacing.lg))
    Row(verticalAlignment = Alignment.CenterVertically) {
        HorizontalDivider(Modifier.weight(1f), color = colors.border)
        Text(
            text = "or",
            style = MaterialTheme.typography.labelSmall,
            color = colors.mutedForeground,
            modifier = Modifier.padding(horizontal = Spacing.sm),
        )
        HorizontalDivider(Modifier.weight(1f), color = colors.border)
    }
    Spacer(Modifier.height(Spacing.lg))
}

@Composable
private fun SignInScreen(
    viewModel: AuthViewModel,
    onRegister: () -> Unit,
    onCycleTheme: () -> Unit,
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var visible by rememberSaveable { mutableStateOf(false) }
    val colors = LocalLexoraColors.current

    AuthPage(
        title = "Sign in",
        subtitle = "Welcome back. Sign in to continue to your workspace.",
        onCycleTheme = onCycleTheme,
    ) {
        GoogleRow()
        LexoraTextField(
            value = email,
            onValueChange = { email = it; viewModel.clearError() },
            label = "Email",
            placeholder = "you@example.com",
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next,
            ),
            enabled = !viewModel.submitting,
        )
        Spacer(Modifier.height(Spacing.md))
        LexoraTextField(
            value = password,
            onValueChange = { password = it; viewModel.clearError() },
            label = "Password",
            placeholder = "Your password",
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
            ),
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            enabled = !viewModel.submitting,
            trailingIcon = {
                IconButton(onClick = { visible = !visible }) {
                    Icon(
                        imageVector = if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = if (visible) "Hide password" else "Show password",
                        tint = colors.mutedForeground,
                    )
                }
            },
        )
        viewModel.error?.let { InlineError(it) }
        Spacer(Modifier.height(Spacing.lg))
        PrimaryButton(
            text = if (viewModel.submitting) "Signing in…" else "Sign in",
            onClick = { viewModel.signIn(email, password) },
            loading = viewModel.submitting,
            enabled = email.isNotBlank() && password.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(Spacing.md))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Don't have an account?",
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedForeground,
            )
            TextButton(onClick = onRegister, enabled = !viewModel.submitting) {
                Text("Register")
            }
        }
    }
}

@Composable
private fun RegisterScreen(
    viewModel: AuthViewModel,
    onSignIn: () -> Unit,
    onCycleTheme: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var visible by rememberSaveable { mutableStateOf(false) }
    val colors = LocalLexoraColors.current

    AuthPage(
        title = "Create account",
        subtitle = "Start organizing your prompts and reusable text.",
        onCycleTheme = onCycleTheme,
    ) {
        GoogleRow()
        LexoraTextField(
            value = name,
            onValueChange = { name = it },
            label = "Display name (optional)",
            placeholder = "Your name",
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Next,
            ),
            enabled = !viewModel.submitting,
        )
        Spacer(Modifier.height(Spacing.md))
        LexoraTextField(
            value = email,
            onValueChange = { email = it; viewModel.clearError() },
            label = "Email",
            placeholder = "you@example.com",
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next,
            ),
            enabled = !viewModel.submitting,
        )
        Spacer(Modifier.height(Spacing.md))
        LexoraTextField(
            value = password,
            onValueChange = { password = it; viewModel.clearError() },
            label = "Password",
            placeholder = "At least 8 characters",
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
            ),
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            enabled = !viewModel.submitting,
            trailingIcon = {
                IconButton(onClick = { visible = !visible }) {
                    Icon(
                        imageVector = if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = if (visible) "Hide password" else "Show password",
                        tint = colors.mutedForeground,
                    )
                }
            },
        )
        viewModel.error?.let { InlineError(it) }
        Spacer(Modifier.height(Spacing.lg))
        PrimaryButton(
            text = if (viewModel.submitting) "Creating account…" else "Create account",
            onClick = { viewModel.register(email, password, name) },
            loading = viewModel.submitting,
            enabled = email.isNotBlank() && password.length >= 8,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(Spacing.md))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Already have an account?",
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedForeground,
            )
            TextButton(onClick = onSignIn, enabled = !viewModel.submitting) {
                Text("Sign in")
            }
        }
    }
}

@Composable
fun MfaScreen(
    challenge: MfaChallenge,
    viewModel: AuthViewModel,
    onCycleTheme: () -> Unit,
) {
    var code by rememberSaveable { mutableStateOf("") }
    val colors = LocalLexoraColors.current

    AuthPage(
        title = "Two-factor authentication",
        subtitle = if (challenge.isTotp) {
            "Enter the 6-digit code from ${challenge.displayName}."
        } else {
            "This account requires an SMS code."
        },
        onCycleTheme = onCycleTheme,
    ) {
        if (!challenge.isTotp) {
            Text(
                text = "SMS two-factor isn't supported in this build. Use the web app or ask an admin to switch this account to an authenticator app.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.warning,
            )
            Spacer(Modifier.height(Spacing.lg))
            PrimaryButton(
                text = "Back to sign in",
                onClick = { viewModel.cancelMfa() },
                modifier = Modifier.fillMaxWidth(),
            )
            return@AuthPage
        }

        LexoraTextField(
            value = code,
            onValueChange = { input ->
                code = input.filter { it.isDigit() }.take(6)
                viewModel.clearError()
            },
            label = "Verification code",
            placeholder = "123456",
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = KeyboardType.NumberPassword,
                imeAction = ImeAction.Done,
            ),
            enabled = !viewModel.submitting,
        )
        viewModel.error?.let { InlineError(it) }
        Spacer(Modifier.height(Spacing.lg))
        PrimaryButton(
            text = if (viewModel.submitting) "Verifying…" else "Verify",
            onClick = { viewModel.verifyMfa(code) },
            loading = viewModel.submitting,
            enabled = code.length == 6,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(Spacing.sm))
        TextButton(
            onClick = { viewModel.cancelMfa() },
            enabled = !viewModel.submitting,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Use a different account")
        }
    }
}

@Composable
fun SplashScreen() {
    val colors = LocalLexoraColors.current
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            LexoraMark(size = 64.dp)
            Spacer(Modifier.height(Spacing.lg))
            CircularProgressIndicator(
                modifier = Modifier.height(20.dp),
                strokeWidth = 2.dp,
                color = colors.primary,
            )
            Spacer(Modifier.height(Spacing.md))
            Text(
                "Opening your workspace…",
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedForeground,
            )
        }
    }
}

@Composable
fun AuthBootErrorScreen(message: String, onRetry: () -> Unit) {
    val colors = LocalLexoraColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(Spacing.xl),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            LexoraMark(size = 56.dp)
            Spacer(Modifier.height(Spacing.lg))
            Text("Can't reach Lexora", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(Spacing.sm))
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.mutedForeground,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(Spacing.lg))
            PrimaryButton("Try again", onRetry)
        }
    }
}

@Composable
fun AuthNotConfiguredScreen(message: String, onRetry: () -> Unit) {
    val colors = LocalLexoraColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(Spacing.xl),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            LexoraMark(size = 56.dp)
            Spacer(Modifier.height(Spacing.lg))
            Text("Build not configured", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(Spacing.sm))
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.mutedForeground,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(Spacing.lg))
            SecondaryButton("Retry", onRetry)
        }
    }
}
