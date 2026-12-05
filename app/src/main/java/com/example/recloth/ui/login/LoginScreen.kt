package com.example.recloth.ui.login

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.recloth.R
import com.example.recloth.ReClothApp
import com.example.recloth.data.auth.AuthRepository
import com.example.recloth.data.auth.AuthUser
import com.example.recloth.data.auth.SignInResult
import com.example.recloth.ui.theme.ReClothTheme
import com.example.recloth.ui.theme.StatusBarIcons
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val signInAvailable: Boolean,
    val inProgress: Boolean = false,
    @StringRes val error: Int? = null,
    /** Set when the user chose to browse without an account (only offered when sign-in is unavailable). */
    val guest: Boolean = false,
)

class LoginViewModel(private val auth: AuthRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(LoginUiState(signInAvailable = auth.isSignInAvailable))
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()
    val user: StateFlow<AuthUser?> = auth.currentUser

    /**
     * The coroutine holds [activityContext] until the account picker returns, so a rotation
     * mid-sign-in keeps the old Activity alive for those few seconds. That's deliberate: running
     * this in viewModelScope is what lets the sign-in survive the rotation instead of being lost.
     */
    fun signIn(activityContext: Context) {
        if (_uiState.value.inProgress) return
        _uiState.update { it.copy(inProgress = true, error = null) }
        viewModelScope.launch {
            val result = auth.signIn(activityContext)
            _uiState.update {
                it.copy(inProgress = false, error = (result as? SignInResult.Failure)?.message)
            }
        }
    }

    fun continueAsGuest() {
        if (!_uiState.value.signInAvailable) _uiState.update { it.copy(guest = true) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as ReClothApp
                LoginViewModel(app.container.auth)
            }
        }
    }
}

@Composable
fun LoginScreen(
    onSignedIn: () -> Unit,
    viewModel: LoginViewModel = viewModel(factory = LoginViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val user by viewModel.user.collectAsStateWithLifecycle()
    val currentOnSignedIn by rememberUpdatedState(onSignedIn)
    val context = LocalContext.current

    LaunchedEffect(user != null, state.guest) {
        if (user != null || state.guest) currentOnSignedIn()
    }

    LoginContent(
        state = state,
        onSignInClick = { viewModel.signIn(context) },
        onGuestClick = viewModel::continueAsGuest,
    )
}

@Composable
private fun LoginContent(
    state: LoginUiState,
    onSignInClick: () -> Unit,
    onGuestClick: () -> Unit,
) {
    StatusBarIcons(lightIcons = true)
    Box(Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.backdrop),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.10f),
                        0.45f to Color.Black.copy(alpha = 0.35f),
                        1f to Color.Black.copy(alpha = 0.85f),
                    )
                )
        )
        // Bottom-aligned when it fits, scrollable when it doesn't (large fonts, landscape).
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Bottom,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(Modifier.widthIn(max = 480.dp)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.displayMedium,
                        color = Color.White,
                        modifier = Modifier.semantics { heading() },
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.login_tagline),
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.9f),
                    )
                    Spacer(Modifier.height(32.dp))

                    state.error?.let { message ->
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics { liveRegion = LiveRegionMode.Polite },
                        ) {
                            Text(
                                text = stringResource(message),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                    }

                    if (state.signInAvailable) {
                        val signingIn = stringResource(R.string.login_signing_in)
                        Button(
                            onClick = onSignInClick,
                            enabled = !state.inProgress,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .semantics { if (state.inProgress) contentDescription = signingIn },
                        ) {
                            if (state.inProgress) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            } else {
                                Text(stringResource(R.string.login_sign_in_google))
                            }
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.login_firebase_missing),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.8f),
                        )
                        Spacer(Modifier.height(16.dp))
                        FilledTonalButton(
                            onClick = onGuestClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                        ) {
                            Text(stringResource(R.string.login_continue_as_guest))
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun LoginPreview() {
    ReClothTheme {
        LoginContent(
            state = LoginUiState(signInAvailable = true, error = R.string.login_error_network),
            onSignInClick = {},
            onGuestClick = {},
        )
    }
}
