package com.buildose.android.ui.account

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Api
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.buildose.android.BuildConfig
import com.buildose.android.data.AccountProfile
import com.buildose.android.di.BuildoseApplication
import com.buildose.android.ui.components.BuildoseCircleIconButton
import com.buildose.android.ui.components.BuildoseErrorState
import com.buildose.android.ui.components.BuildoseHeroBand
import com.buildose.android.ui.components.BuildoseLoadingState
import com.buildose.android.ui.components.BuildoseSectionHeader
import com.buildose.android.ui.components.BuildoseSpecCard
import com.buildose.android.ui.components.BuildoseStatusBadge
import com.buildose.android.ui.components.BuildoseTechSpecChip
import com.buildose.android.ui.components.statusToneFor
import com.buildose.android.ui.theme.BuildoseAccentDecorative
import com.buildose.android.ui.theme.BuildoseBandInk
import com.buildose.android.ui.theme.BuildoseBandMute
import com.buildose.android.ui.theme.BuildoseCharcoal
import com.buildose.android.ui.theme.BuildoseTheme

@Composable
fun AccountScreen(
  onLogout: () -> Unit,
  modifier: Modifier = Modifier,
  onBack: (() -> Unit)? = null,
  contentBottomPadding: Dp = 0.dp,
  viewModel: AccountViewModel = viewModel {
    val container = BuildoseApplication.getContainer()
    AccountViewModel(container.accountRepository, container.authRepository)
  },
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  AccountScreenContent(
    uiState = uiState,
    onRetry = { viewModel.loadProfile() },
    onBack = onBack,
    onLogoutClick = {
      viewModel.logout()
      onLogout()
    },
    contentBottomPadding = contentBottomPadding,
    modifier = modifier,
  )
}

@Composable
internal fun AccountScreenContent(
  uiState: AccountUiState,
  onRetry: () -> Unit,
  onLogoutClick: () -> Unit,
  onBack: (() -> Unit)? = null,
  contentBottomPadding: Dp = 0.dp,
  modifier: Modifier = Modifier,
) {
  val haptics = LocalHapticFeedback.current

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(MaterialTheme.colorScheme.surfaceContainerLowest)
          .statusBarsPadding(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (onBack != null) {
              BuildoseCircleIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                onClick = onBack,
                size = 38.dp,
                iconSize = 19.dp,
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
              )
            }
            Column {
              Text(
                text = "Account",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "Workspace & OAuth Session",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          BuildoseCircleIconButton(
            icon = Icons.Rounded.Refresh,
            contentDescription = "Refresh profile",
            onClick = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onRetry()
            },
            size = 38.dp,
            iconSize = 19.dp,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
          )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      }
    },
  ) { innerPadding ->
    when (uiState) {
      is AccountUiState.Loading -> {
        BuildoseLoadingState(
          message = "Loading workspace profile...",
          modifier = Modifier
            .padding(innerPadding)
            .padding(bottom = contentBottomPadding),
        )
      }

      is AccountUiState.Error -> {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .padding(bottom = contentBottomPadding),
        ) {
          Box(modifier = Modifier.weight(1f)) {
            BuildoseErrorState(
              icon = Icons.Rounded.CloudOff,
              title = "Unable to load profile",
              message = uiState.throwable.message ?: "Check your connection and try again.",
              onRetry = onRetry,
            )
          }
          SignOutButton(
            onClick = onLogoutClick,
            modifier = Modifier.padding(16.dp),
          )
        }
      }

      is AccountUiState.Success -> {
        val profile = uiState.profile
        LazyColumn(
          modifier = Modifier
            .fillMaxSize()
            .consumeWindowInsets(innerPadding),
          contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = innerPadding.calculateTopPadding() + 8.dp,
            bottom = innerPadding.calculateBottomPadding() + contentBottomPadding + 28.dp,
          ),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          item(key = "profile_card") {
            BuildoseHeroBand {
              Row(
                modifier = Modifier.padding(22.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
              ) {
                Surface(
                  modifier = Modifier.size(60.dp),
                  shape = RoundedCornerShape(16.dp),
                  color = BuildoseAccentDecorative,
                  contentColor = BuildoseCharcoal,
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Icons.Rounded.Person,
                      contentDescription = null,
                      modifier = Modifier.size(30.dp),
                    )
                  }
                }
                Column(
                  modifier = Modifier.weight(1f),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Text(
                    text = profile.displayName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = BuildoseBandInk,
                  )
                  Text(
                    text = profile.email,
                    style = MaterialTheme.typography.bodyMedium,
                    color = BuildoseBandMute,
                  )
                  val badgeLabel = profile.roles.firstOrNull()?.replaceFirstChar { it.uppercase() }
                    ?: profile.verificationStatus
                    ?: "Verified"
                  BuildoseStatusBadge(
                    label = badgeLabel,
                    tone = statusToneFor(profile.verificationStatus ?: "ACTIVE"),
                    icon = Icons.Rounded.VerifiedUser,
                  )
                }
              }
            }
          }

          item(key = "workspace_header") {
            BuildoseSectionHeader(title = "Workspace & Security")
          }

          item(key = "workspace_details") {
            BuildoseSpecCard {
              Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
                profile.companyName?.let { company ->
                  AccountDetailRow(
                    icon = Icons.Rounded.Apartment,
                    label = profile.designation ?: "Organization",
                    value = listOfNotNull(company, profile.location).joinToString(" · "),
                  )
                  HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
                profile.phone?.takeIf { it.isNotBlank() }?.let { phone ->
                  AccountDetailRow(
                    icon = Icons.Rounded.Phone,
                    label = "Phone",
                    value = phone,
                  )
                  HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
                AccountDetailRow(
                  icon = Icons.Rounded.Badge,
                  label = "Account ID",
                  value = profile.id,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                AccountDetailRow(
                  icon = Icons.Rounded.Api,
                  label = "GraphQL Endpoint",
                  value = BuildConfig.GRAPHQL_ENDPOINT,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  BuildoseTechSpecChip(label = "OAuth 2.1 + PKCE")
                  BuildoseTechSpecChip(label = "AES-256 Keystore")
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                AccountDetailRow(
                  icon = Icons.Rounded.Lock,
                  label = "Token Storage",
                  value = "EncryptedSharedPreferences (AES-256)",
                )
              }
            }
          }

          item(key = "logout_btn") {
            SignOutButton(onClick = onLogoutClick)
          }
        }
      }
    }
  }
}

@Composable
private fun SignOutButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  FilledTonalButton(
    onClick = onClick,
    modifier = modifier
      .fillMaxWidth()
      .height(54.dp),
    shape = CircleShape,
    colors = ButtonDefaults.filledTonalButtonColors(
      containerColor = MaterialTheme.colorScheme.errorContainer,
      contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ),
  ) {
    Icon(
      imageVector = Icons.AutoMirrored.Rounded.Logout,
      contentDescription = null,
      modifier = Modifier.size(20.dp),
    )
    Spacer(modifier = Modifier.size(8.dp))
    Text(
      text = "Sign out",
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.SemiBold,
    )
  }
}

@Composable
private fun AccountDetailRow(
  icon: ImageVector,
  label: String,
  value: String,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.primary,
      modifier = Modifier.size(20.dp),
    )
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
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
fun AccountScreenPreview() {
  BuildoseTheme {
    AccountScreenContent(
      uiState = AccountUiState.Success(
        AccountProfile(
          id = "usr_88412",
          displayName = "Arjun Mehta",
          email = "arjun@vanguardinfra.in",
          phone = "+91 98450 11223",
          roles = listOf("builder"),
          companyName = "Vanguard InfraBuild",
          designation = "Procurement Lead",
          location = "Bengaluru, Karnataka",
          verificationStatus = "VERIFIED",
        ),
      ),
      onRetry = {},
      onLogoutClick = {},
    )
  }
}
