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
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kancingo.app.R
import com.kancingo.app.ui.home.TimeBankUiState
import com.kancingo.app.ui.theme.KancingoColors

/**
 * Reusable Time Bank section header and card prepared for daily usage tracking.
 * Renders an honest unavailable state until the Time Bank mechanism is implemented.
 */
@Composable
fun TimeBankCard(
    state: TimeBankUiState,
    onOpenTimeBankClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val minutesText: String
    val captionText: String

    when (state) {
        TimeBankUiState.Loading -> {
            minutesText = stringResource(id = R.string.time_bank_unavailable_value)
            captionText = stringResource(id = R.string.time_bank_loading_message)
        }

        is TimeBankUiState.Available -> {
            minutesText = state.remainingMinutes.toString()
            captionText = stringResource(
                id = R.string.time_bank_used_of_total,
                state.usedMinutes,
                state.totalMinutes,
            )
        }

        is TimeBankUiState.Unavailable -> {
            minutesText = stringResource(id = R.string.time_bank_unavailable_value)
            captionText = if (state.policyMaxApprovedMinutes != null) {
                stringResource(
                    id = R.string.time_bank_unavailable_with_policy,
                    state.policyMaxApprovedMinutes,
                )
            } else {
                stringResource(id = R.string.time_bank_unavailable_message)
            }
        }

        is TimeBankUiState.Error -> {
            minutesText = stringResource(id = R.string.time_bank_unavailable_value)
            captionText = stringResource(id = R.string.time_bank_error_message)
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable(role = Role.Button, onClick = onOpenTimeBankClick)
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(id = R.string.time_bank_section_title),
                color = KancingoColors.DashboardTextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Icon(
                painter = painterResource(id = R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = KancingoColors.DashboardTextSecondary,
                modifier = Modifier.size(20.dp),
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            onClick = onOpenTimeBankClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = KancingoColors.SurfaceWhite,
            border = BorderStroke(1.dp, KancingoColors.DashboardCardBorder),
            shadowElevation = 1.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.time_bank_remaining_label),
                    color = KancingoColors.DashboardTextSecondary,
                    fontSize = 13.5.sp,
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = minutesText,
                            color = KancingoColors.DashboardTextPrimary,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(id = R.string.time_bank_unit_minutes),
                            color = KancingoColors.DashboardTextSecondary,
                            fontSize = 15.sp,
                            modifier = Modifier.padding(bottom = 5.dp),
                        )
                    }

                    Icon(
                        painter = painterResource(id = R.drawable.ic_clock_outline),
                        contentDescription = null,
                        tint = KancingoColors.DashboardTextSecondary,
                        modifier = Modifier.size(22.dp),
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (state is TimeBankUiState.Loading) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = KancingoColors.ProgressFill,
                        trackColor = KancingoColors.ProgressTrack,
                        strokeCap = StrokeCap.Round,
                    )
                } else {
                    val progressFraction = when (state) {
                        is TimeBankUiState.Available -> state.progressPercent / 100f
                        else -> 0f
                    }
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = KancingoColors.ProgressFill,
                        trackColor = KancingoColors.ProgressTrack,
                        strokeCap = StrokeCap.Round,
                        gapSize = 0.dp,
                        drawStopIndicator = {},
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = captionText,
                    color = KancingoColors.DashboardTextSecondary,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                )
            }
        }
    }
}
