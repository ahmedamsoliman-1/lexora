package com.lexora.app.navigation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lexora.app.core.auth.AuthState
import com.lexora.app.core.designsystem.LexoraTheme
import com.lexora.app.core.designsystem.resolveDark
import com.lexora.app.core.prefs.ThemeMode
import com.lexora.app.core.ui.AuroraBackground
import com.lexora.app.feature.auth.AuthBootErrorScreen
import com.lexora.app.feature.auth.AuthFlow
import com.lexora.app.feature.auth.AuthNotConfiguredScreen
import com.lexora.app.feature.auth.AuthViewModel
import com.lexora.app.feature.auth.MfaScreen
import com.lexora.app.feature.auth.SplashScreen

@Composable
fun LexoraRoot(rootViewModel: RootViewModel = hiltViewModel()) {
    val authState by rootViewModel.authState.collectAsStateWithLifecycle()
    val preferences by rootViewModel.preferences.collectAsStateWithLifecycle()
    val syncStatus by rootViewModel.syncStatus.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val systemDark = isSystemInDarkTheme()
    val dark = resolveDark(preferences.theme, systemDark)

    LaunchedEffect(Unit) {
        rootViewModel.notices.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val cycleTheme = {
        val next = when (preferences.theme) {
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.SYSTEM
            ThemeMode.SYSTEM -> ThemeMode.LIGHT
        }
        rootViewModel.updatePreferences { it.copy(theme = next) }
    }

    LexoraTheme(
        mode = preferences.theme,
        accent = preferences.accent,
        reducedMotion = preferences.reducedMotion,
    ) {
        AuroraBackground {
            Box(Modifier.fillMaxSize()) {
                when (val state = authState) {
                    AuthState.Loading -> SplashScreen()

                    is AuthState.NotConfigured -> AuthNotConfiguredScreen(
                        message = state.message,
                        onRetry = rootViewModel::retryBootstrap,
                    )

                    is AuthState.Failure -> AuthBootErrorScreen(
                        message = state.message,
                        onRetry = rootViewModel::retryBootstrap,
                    )

                    AuthState.SignedOut -> AuthFlow(
                        viewModel = hiltViewModel<AuthViewModel>(),
                        authState = state,
                        onCycleTheme = cycleTheme,
                        dark = dark,
                    )

                    is AuthState.MfaRequired -> MfaScreen(
                        challenge = state.challenge,
                        viewModel = hiltViewModel<AuthViewModel>(),
                        onCycleTheme = cycleTheme,
                    )

                    is AuthState.SignedIn -> WorkspaceShell(
                        user = state.user,
                        preferences = preferences,
                        syncStatus = syncStatus,
                        onUpdatePreferences = rootViewModel::updatePreferences,
                        onResetPreferences = rootViewModel::resetPreferences,
                        onSignOut = rootViewModel::signOut,
                    )
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(
                                WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal,
                            ),
                        )
                        .padding(horizontal = 16.dp, vertical = 72.dp),
                )
            }
        }
    }
}
