package com.kancingo.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kancingo.app.R
import com.kancingo.app.ui.home.ProtectionStatusUiState
import com.kancingo.app.ui.theme.KancingoColors

/**
 * Reusable Forest Green Protection Status card strictly driven by backend policy sync
 * (GET /api/v1/users/me). Never hardcodes an active protection status or app count.
 */
@Composable
fun ProtectionStatusCard(
    state: ProtectionStatusUiState,
    onCardClick: () -> Unit,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val statusLabel: String
    val modeTitle: String
    val subtitle: String
    val showSpinner = state is ProtectionStatusUiState.Loading
    val showRetry = state is ProtectionStatusUiState.Error || state is ProtectionStatusUiState.Unavailable

    when (state) {
        ProtectionStatusUiState.Loading -> {
            statusLabel = stringResource(id = R.string.protection_status_loading_label)
            modeTitle = stringResource(id = R.string.protection_status_loading_title)
            subtitle = stringResource(id = R.string.protection_status_loading_subtitle)
        }

        is ProtectionStatusUiState.Loaded -> {
            val limits = state.policyLimits
            statusLabel = if (state.isProtectionActive == true) {
                stringResource(id = R.string.protection_status_active)
            } else {
                stringResource(id = R.string.protection_status_policy_synced)
            }
            modeTitle = state.protectionModeLabel
                ?: stringResource(id = R.string.protection_mode_policy_minutes, limits.maxApprovedMinutes)
            subtitle = if (state.protectedAppCount != null) {
                stringResource(id = R.string.protection_apps_count_format, state.protectedAppCount)
            } else {
                stringResource(
                    id = R.string.protection_policy_detail_format,
                    limits.maxRequestsPerHour,
                    limits.maxRequestsPerDay,
                )
            }
        }

        is ProtectionStatusUiState.Error -> {
            statusLabel = stringResource(id = R.string.protection_status_error_label)
            modeTitle = stringResource(id = R.string.protection_status_error_title)
            subtitle = state.message
        }

        ProtectionStatusUiState.Unavailable -> {
            statusLabel = stringResource(id = R.string.protection_status_unavailable_label)
            modeTitle = stringResource(id = R.string.protection_status_unavailable_title)
            subtitle = stringResource(id = R.string.protection_status_unavailable_subtitle)
        }
    }

    Surface(
        onClick = onCardClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = KancingoColors.ForestGreen,
        shadowElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_shield_check),
                    contentDescription = null,
                    tint = KancingoColors.OnForestPrimary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = statusLabel,
                    color = KancingoColors.OnForestSecondary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                )
                if (showSpinner) {
                    CircularProgressIndicator(
                        color = KancingoColors.OnForestPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp),
                    )
                } else {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_chevron_right),
                        contentDescription = stringResource(id = R.string.cd_open_locker),
                        tint = KancingoColors.OnForestSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = modeTitle,
                color = KancingoColors.OnForestPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.2).sp,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = subtitle,
                color = KancingoColors.OnForestSecondary,
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
            )

            if (showRetry) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    modifier = Modifier.clickable(
                        role = Role.Button,
                        onClick = onRetryClick,
                    ),
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                ) {
                    Text(
                        text = stringResource(id = R.string.backend_sync_action_retry),
                        color = KancingoColors.OnForestPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}
