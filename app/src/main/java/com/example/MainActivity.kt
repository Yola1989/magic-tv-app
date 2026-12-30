package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.localization.ProvideAppLocale
import com.example.ui.ActiveOverlay
import com.example.ui.AuthViewModel
import com.example.ui.LibraryViewModel
import com.example.ui.MainViewModel
import com.example.ui.VodViewModel
import com.example.ui.screens.AboutAppDialog
import com.example.ui.screens.ConnectionGuideDialog
import com.example.ui.screens.DeleteAccountDialog
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MainShellScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.MagicTvTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            MagicTvApp()
        }
    }
}

@Composable
fun MagicTvApp(
    mainViewModel: MainViewModel = viewModel(),
    authViewModel: AuthViewModel = viewModel(),
    libraryViewModel: LibraryViewModel = viewModel(),
    vodViewModel: VodViewModel = viewModel()
) {
    val mainState by mainViewModel.uiState.collectAsStateWithLifecycle()
    val accountsState by authViewModel.uiState.collectAsStateWithLifecycle()
    val libraryState by libraryViewModel.uiState.collectAsStateWithLifecycle()
    val vodState by vodViewModel.uiState.collectAsStateWithLifecycle()

    val screenKey = when {
        mainState.showSplash -> "splash"
        accountsState.activeAccount != null && !accountsState.form.isAddingAccount -> "hub"
        else -> "login"
    }

    ProvideAppLocale(language = mainState.language) {
        MagicTvTheme(isArabic = mainState.language.isRtl) {
            AnimatedContent(
                targetState = screenKey,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "magic_root_transition"
            ) { destination ->
                when (destination) {
                    "splash" -> SplashScreen(onFinished = mainViewModel::completeSplash)
                    "hub" -> {
                        val active = accountsState.activeAccount
                        if (active != null) {
                            MainShellScreen(
                                mainState = mainState,
                                accountsState = accountsState,
                                libraryState = libraryState,
                                vodState = vodState,
                                activeAccount = active,
                                authViewModel = authViewModel,
                                libraryViewModel = libraryViewModel,
                                vodViewModel = vodViewModel,
                                onSelectLanguage = mainViewModel::setLanguage,
                                onSelectMode = mainViewModel::setInterfaceMode,
                                onSelectDefaultAspect = mainViewModel::setDefaultAspectMode,
                                onToggleAutoNext = mainViewModel::setAutoNextEpisode,
                                onToggleSubtitlesDefault = mainViewModel::setSubtitlesEnabledByDefault,
                                onSelectPreferredAudio = mainViewModel::setPreferredAudioLanguage,
                                onClearImageCache = mainViewModel::clearImageCache,
                                onClearEpgCache = mainViewModel::clearEpgCache,
                                onDismissSettingsNotice = mainViewModel::dismissSettingsNotice,
                                onOpenAbout = mainViewModel::openAboutApp
                            )
                        }
                    }
                    else -> LoginScreen(
                        mainState = mainState,
                        accountsState = accountsState,
                        authViewModel = authViewModel,
                        onSelectLanguage = mainViewModel::setLanguage,
                        onSelectMode = mainViewModel::setInterfaceMode,
                        onOpenGuide = mainViewModel::openConnectionGuide,
                        onOpenAbout = mainViewModel::openAboutApp,
                        onReplaySplash = mainViewModel::replaySplash
                    )
                }
            }

            when (mainState.activeOverlay) {
                ActiveOverlay.ConnectionGuide -> ConnectionGuideDialog(
                    onDismiss = mainViewModel::dismissOverlay
                )
                ActiveOverlay.AboutApp -> AboutAppDialog(
                    language = mainState.language,
                    onDismiss = mainViewModel::dismissOverlay
                )
                ActiveOverlay.None -> Unit
            }

            accountsState.form.pendingDeleteAccount?.let { accountToDelete ->
                DeleteAccountDialog(
                    account = accountToDelete,
                    onConfirm = authViewModel::confirmDeleteAccount,
                    onDismiss = authViewModel::cancelDeleteAccount
                )
            }
        }
    }
}
