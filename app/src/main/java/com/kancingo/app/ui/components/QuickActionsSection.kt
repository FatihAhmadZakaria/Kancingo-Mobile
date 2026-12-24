package com.kancingo.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kancingo.app.R
import com.kancingo.app.ui.theme.KancingoColors

/**
 * Reusable side-by-side Quick Actions component for App Locker and AI Request.
 */
@Composable
fun QuickActionsSection(
    onAppLockerClick: () -> Unit,
    onAiRequestClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(id = R.string.quick_actions_title),
            color = KancingoColors.DashboardTextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            QuickActionCard(
                iconRes = R.drawable.ic_lock_outline,
                iconTint = KancingoColors.ForestGreen,
                title = stringResource(id = R.string.quick_action_app_locker_title),
                description = stringResource(id = R.string.quick_action_app_locker_desc),
                descriptionColor = KancingoColors.DashboardTextSecondary,
                backgroundColor = KancingoColors.QuickLockerBg,
                borderColor = KancingoColors.QuickLockerBorder,
                onClick = onAppLockerClick,
                modifier = Modifier.weight(1f),
            )

            QuickActionCard(
                iconRes = R.drawable.ic_sparkles_outline,
                iconTint = KancingoColors.EarthBrown,
                title = stringResource(id = R.string.quick_action_ai_request_title),
                description = stringResource(id = R.string.quick_action_ai_request_desc),
                descriptionColor = KancingoColors.EarthBrown,
                backgroundColor = KancingoColors.QuickAiBg,
                borderColor = KancingoColors.QuickAiBorder,
                onClick = onAiRequestClick,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun QuickActionCard(
    @DrawableRes iconRes: Int,
    iconTint: Color,
    title: String,
    description: String,
    descriptionColor: Color,
    backgroundColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 116.dp)
                .padding(18.dp),
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                color = KancingoColors.DashboardTextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = description,
                color = descriptionColor,
                fontSize = 13.sp,
            )
        }
    }
}
