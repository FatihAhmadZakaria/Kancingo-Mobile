package com.kancingo.app.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kancingo.app.R
import com.kancingo.app.data.remote.PolicyLimitsDto
import com.kancingo.app.ui.theme.KancingoColors
import com.kancingo.app.ui.theme.KancingoTheme

@Composable
fun AiRequestPlaceholderScreen(
    policyLimits: PolicyLimitsDto?,
    onNavigateBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KancingoColors.WarmWhite)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier.size(44.dp),
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_arrow_back),
                    contentDescription = stringResource(id = R.string.cd_navigate_back),
                    tint = KancingoColors.DashboardTextPrimary,
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(id = R.string.placeholder_ai_request_title),
                color = KancingoColors.DashboardTextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = KancingoColors.SurfaceWhite,
            border = BorderStroke(1.dp, KancingoColors.DashboardCardBorder),
            shadowElevation = 1.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = KancingoColors.SageGreenSurface,
                    border = BorderStroke(1.dp, KancingoColors.SageGreen),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_sparkles_outline),
                            contentDescription = null,
                            tint = KancingoColors.EarthBrown,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(id = R.string.placeholder_badge_coming_soon),
                            color = KancingoColors.SageGreenText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(id = R.string.placeholder_ai_request_subtitle),
                    color = KancingoColors.DashboardTextSecondary,
                    fontSize = 14.5.sp,
                    lineHeight = 21.sp,
                )

                if (policyLimits != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = KancingoColors.SageGreenSurface,
                        border = BorderStroke(1.dp, KancingoColors.SageGreen),
                    ) {
                        Text(
                            text = stringResource(
                                id = R.string.placeholder_ai_request_policy_note,
                                policyLimits.maxRequestedMinutes,
                                policyLimits.maxApprovedMinutes,
                            ),
                            color = KancingoColors.SageGreenText,
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                OutlinedButton(
                    onClick = onNavigateBack,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, KancingoColors.EarthBrown),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = KancingoColors.SurfaceWhite,
                        contentColor = KancingoColors.EarthBrown,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.placeholder_back_to_dashboard),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Preview(name = "AI Request Placeholder", showSystemUi = true)
@Composable
private fun AiRequestPlaceholderPreview() {
    KancingoTheme {
        AiRequestPlaceholderScreen(
            policyLimits = PolicyLimitsDto(30, 15, 5, 10, 30),
            onNavigateBack = {},
        )
    }
}
