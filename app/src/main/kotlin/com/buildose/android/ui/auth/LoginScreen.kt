package com.buildose.android.ui.auth

import android.app.Activity
import android.content.Intent
import android.content.res.Configuration
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Architecture
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.RequestQuote
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.buildose.android.R
import com.buildose.android.auth.AuthRepository
import com.buildose.android.di.BuildoseApplication
import com.buildose.android.ui.components.BuildoseCircleIconButton
import com.buildose.android.ui.components.BuildoseHeroBand
import com.buildose.android.ui.components.BuildoseSpecCard
import com.buildose.android.ui.theme.BuildoseAccentDecorative
import com.buildose.android.ui.theme.BuildoseBandInk
import com.buildose.android.ui.theme.BuildoseBandMute
import com.buildose.android.ui.theme.BuildoseTheme

@Composable
fun LoginScreen(
  modifier: Modifier = Modifier,
  viewModel: LoginViewModel = viewModel {
    LoginViewModel(BuildoseApplication.getContainer().authRepository)
  },
  headline: String = "Source structural materials, run dealer RFQs, and track deliveries to site.",
  promptTitle: String = "Workspace sign-in",
  promptBody: String = "Authenticate with your Buildose account via OAuth 2.1 with PKCE to access projects, RFQs, and live orders.",
  contentBottomPadding: Dp = 0.dp,
  onBack: (() -> Unit)? = null,
  onLoginSuccess: () -> Unit,
) {
  val authState by viewModel.authState.collectAsStateWithLifecycle()
  var showError by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf("") }

  val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
    if (result.resultCode == Activity.RESULT_OK) {
      result.data?.data?.let { uri ->
        viewModel.handleAuthCallback(uri)
      }
    }
  }

  LaunchedEffect(authState) {
    when (val state = authState) {
      AuthRepository.AuthState.Authenticated -> onLoginSuccess()
      is AuthRepository.AuthState.Error -> {
        showError = true
        errorMessage = state.message
      }
      else -> Unit
    }
  }

  LoginScreenContent(
    modifier = modifier,
    isAuthenticated = authState == AuthRepository.AuthState.Authenticated,
    showError = showError,
    errorMessage = errorMessage,
    headline = headline,
    promptTitle = promptTitle,
    promptBody = promptBody,
    contentBottomPadding = contentBottomPadding,
    onBack = onBack,
    onLoginClick = {
      val authUrl = viewModel.getAuthUrl()
      val intent = Intent(Intent.ACTION_VIEW, authUrl).apply {
        addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY)
      }
      launcher.launch(intent)
    },
  )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
internal fun LoginScreenContent(
  isAuthenticated: Boolean,
  showError: Boolean,
  errorMessage: String,
  onLoginClick: () -> Unit,
  modifier: Modifier = Modifier,
  headline: String = "Source structural materials, run dealer RFQs, and track deliveries to site.",
  promptTitle: String = "Workspace sign-in",
  promptBody: String = "Authenticate with your Buildose account via OAuth 2.1 with PKCE to access projects, RFQs, and live orders.",
  contentBottomPadding: Dp = 0.dp,
  onBack: (() -> Unit)? = null,
) {
  Box(
    modifier = modifier
      .fillMaxSize()
      .safeDrawingPadding()
      .verticalScroll(rememberScrollState())
      .padding(
        start = 20.dp,
        end = 20.dp,
        top = 24.dp,
        bottom = 24.dp + contentBottomPadding,
      ),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 440.dp),
      verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
      if (onBack != null) {
        BuildoseCircleIconButton(
          icon = Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = "Back",
          onClick = onBack,
          size = 40.dp,
          iconSize = 20.dp,
        )
      }

      // Matte Charcoal architectural hero band with Signal Orange mark
      BuildoseHeroBand {
        Column(
          modifier = Modifier.padding(28.dp),
          verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Surface(
              modifier = Modifier.size(54.dp),
              shape = RoundedCornerShape(14.dp),
              color = BuildoseAccentDecorative,
              contentColor = Color(0xFF141416),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Rounded.Architecture,
                  contentDescription = null,
                  modifier = Modifier.size(28.dp),
                )
              }
            }
            Column {
              Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = BuildoseBandInk,
              )
              Text(
                text = "Construction Materials Platform",
                style = MaterialTheme.typography.bodySmall,
                color = BuildoseBandMute,
              )
            }
          }

          Text(
            text = headline,
            style = MaterialTheme.typography.headlineSmall,
            color = BuildoseBandInk,
          )

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            LoginCapabilityChip(icon = Icons.Rounded.Apartment, label = "Project BOQs")
            LoginCapabilityChip(icon = Icons.Rounded.RequestQuote, label = "Dealer Quotes")
            LoginCapabilityChip(icon = Icons.Rounded.LocalShipping, label = "Site POD")
          }
        }
      }

      // Sign-in specification sheet card
      BuildoseSpecCard {
        Column(
          modifier = Modifier.padding(24.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.VerifiedUser,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = promptTitle,
              style = MaterialTheme.typography.titleMedium,
            )
          }

          Text(
            text = promptBody,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          if (showError && errorMessage.isNotBlank()) {
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.errorContainer,
              contentColor = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.ErrorOutline,
                  contentDescription = null,
                  modifier = Modifier.size(20.dp),
                )
                Text(
                  text = errorMessage,
                  style = MaterialTheme.typography.bodySmall,
                )
              }
            }
          }

          Button(
            onClick = onLoginClick,
            modifier = Modifier
              .fillMaxWidth()
              .height(56.dp),
            enabled = !isAuthenticated,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
          ) {
            if (isAuthenticated) {
              LoadingIndicator(
                modifier = Modifier.size(26.dp),
                color = MaterialTheme.colorScheme.onPrimary,
              )
            } else {
              Text(
                text = "Sign in with Buildose",
                style = MaterialTheme.typography.titleMedium,
              )
              Spacer(modifier = Modifier.size(8.dp))
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
              )
            }
          }

          Text(
            text = "By continuing, you agree to Buildose Terms of Service and Privacy Policy.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    }
  }
}

@Composable
private fun LoginCapabilityChip(
  icon: ImageVector,
  label: String,
) {
  Surface(
    shape = CircleShape,
    color = Color.White.copy(alpha = 0.08f),
    contentColor = BuildoseBandInk,
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        modifier = Modifier.size(15.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
      )
    }
  }
}

@Preview(name = "Light", showBackground = true, showSystemUi = true)
@Preview(
  name = "Dark",
  showBackground = true,
  showSystemUi = true,
  uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
fun LoginScreenPreview() {
  BuildoseTheme {
    Surface(color = MaterialTheme.colorScheme.background) {
      LoginScreenContent(
        isAuthenticated = false,
        showError = false,
        errorMessage = "",
        onLoginClick = {},
      )
    }
  }
}

@Preview(name = "Error", showBackground = true, showSystemUi = true)
@Composable
fun LoginScreenErrorPreview() {
  BuildoseTheme {
    Surface(color = MaterialTheme.colorScheme.background) {
      LoginScreenContent(
        isAuthenticated = false,
        showError = true,
        errorMessage = "Authorization cancelled before completion. Please try again.",
        onLoginClick = {},
      )
    }
  }
}
