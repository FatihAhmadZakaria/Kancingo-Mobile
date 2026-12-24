package com.kancingo.app.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kancingo.app.R
import com.kancingo.app.ui.home.CapybaraMood
import com.kancingo.app.ui.home.CapybaraMoodUiState
import com.kancingo.app.ui.theme.KancingoColors

private data class CapybaraMoodVisuals(
    @param:DrawableRes val mascotRes: Int,
    @param:DrawableRes val moodIconRes: Int,
    @param:StringRes val titleRes: Int,
    @param:StringRes val messageRes: Int,
)

/**
 * Reusable Hero Card combining the separate lakeside landscape backdrop, replaceable
 * Capybara mascot illustration, and supportive mood status.
 */
@Composable
fun CapybaraHeroCard(
    state: CapybaraMoodUiState,
    modifier: Modifier = Modifier,
) {
    val visuals = when (state) {
        is CapybaraMoodUiState.Active -> when (state.mood) {
            CapybaraMood.HAPPY -> CapybaraMoodVisuals(
                mascotRes = R.drawable.ic_capybara_mood_happy,
                moodIconRes = R.drawable.ic_mood_heart,
                titleRes = R.string.mood_happy_title,
                messageRes = R.string.mood_happy_message,
            )

            CapybaraMood.THINKING -> CapybaraMoodVisuals(
                mascotRes = R.drawable.ic_capybara_mood_thinking,
                moodIconRes = R.drawable.ic_mood_thinking,
                titleRes = R.string.mood_thinking_title,
                messageRes = R.string.mood_thinking_message,
            )

            CapybaraMood.CONCERNED -> CapybaraMoodVisuals(
                mascotRes = R.drawable.ic_capybara_mood_concerned,
                moodIconRes = R.drawable.ic_status_alert,
                titleRes = R.string.mood_concerned_title,
                messageRes = R.string.mood_concerned_message,
            )

            CapybaraMood.PROUD -> CapybaraMoodVisuals(
                mascotRes = R.drawable.ic_capybara_mood_proud,
                moodIconRes = R.drawable.ic_mood_proud,
                titleRes = R.string.mood_proud_title,
                messageRes = R.string.mood_proud_message,
            )
        }

        CapybaraMoodUiState.Unavailable -> CapybaraMoodVisuals(
            mascotRes = R.drawable.ic_capybara_mood_neutral,
            moodIconRes = R.drawable.ic_mood_heart,
            titleRes = R.string.mood_unavailable_title,
            messageRes = R.string.mood_unavailable_message,
        )
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = KancingoColors.SoftMint,
        border = BorderStroke(1.dp, KancingoColors.HeroBorder),
        shadowElevation = 1.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Separate landscape and mascot assets so final artwork can be swapped independently
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.bg_hero_landscape),
                    contentDescription = stringResource(id = R.string.cd_hero_landscape),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Image(
                    painter = painterResource(id = visuals.mascotRes),
                    contentDescription = stringResource(id = R.string.cd_hero_capybara),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp)
                        .size(width = 116.dp, height = 96.dp),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(KancingoColors.SoftMint)
                    .padding(horizontal = 18.dp, vertical = 15.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(id = visuals.moodIconRes),
                        contentDescription = null,
                        tint = KancingoColors.ForestGreen,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(id = visuals.titleRes),
                        color = KancingoColors.DashboardTextPrimary,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = stringResource(id = visuals.messageRes),
                    color = KancingoColors.DashboardTextSecondary,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                )
            }
        }
    }
}
