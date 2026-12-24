package com.kancingo.app.ui.home

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kancingo.app.R
import com.kancingo.app.auth.AuthUser
import com.kancingo.app.data.remote.PolicyLimitsDto
import com.kancingo.app.data.remote.UserMeDto
import com.kancingo.app.ui.components.CapybaraHeroCard
import com.kancingo.app.ui.components.KancingoBottomNavBar
import com.kancingo.app.ui.components.KancingoBrandHeader
import com.kancingo.app.ui.components.ProtectionStatusCard
import com.kancingo.app.ui.components.QuickActionsSection
import com.kancingo.app.ui.components.TimeBankCard
import com.kancingo.app.ui.theme.KancingoColors
import com.kancingo.app.ui.theme.KancingoTheme

@Composable
fun HomeScreen(
    state: HomeUiState,
    onSelectTab: (HomeTab) -> Unit,
    onOpenAiRequest: () -> Unit,
    onRetryBackendSync: () -> Unit,
    onLogoutClick: () -> Unit,
) {
    BackHandler(enabled = state.selectedTab != HomeTab.HOME) {
        onSelectTab(HomeTab.HOME)
    }

    Scaffold(
        containerColor = KancingoColors.WarmWhite,
        contentWindowInsets = WindowInsets.statusBars,
        bottomBar = {
            KancingoBottomNavBar(
                selectedTab = state.selectedTab,
                onTabSelected = onSelectTab,
            )
        },
    ) { innerPadding ->
        Crossfade(
            targetState = state.selectedTab,
            label = "HomeTabCrossfade",
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) { tab ->
            when (tab) {
                HomeTab.HOME -> HomeDashboardTab(
                    state = state,
                    onAvatarClick = { onSelectTab(HomeTab.SETTINGS) },
                    onOpenLocker = { onSelectTab(HomeTab.LOCKER) },
                    onOpenStats = { onSelectTab(HomeTab.STATS) },
                    onOpenAiRequest = onOpenAiRequest,
                    onRetryBackendSync = onRetryBackendSync,
                )

                HomeTab.LOCKER -> PlaceholderTabContent(
                    title = stringResource(id = R.string.placeholder_locker_title),
                    subtitle = stringResource(id = R.string.placeholder_locker_subtitle),
                    badgeIconRes = R.drawable.ic_lock_outline,
                    policyNote = state.backendUser?.policyLimits?.let { limits ->
                        stringResource(
                            id = R.string.placeholder_locker_policy_note,
                            limits.maxApprovedMinutes,
                            limits.maxRequestsPerHour,
                            limits.maxRequestsPerDay,
                        )
                    },
                    onBackHome = { onSelectTab(HomeTab.HOME) },
                )

                HomeTab.STATS -> PlaceholderTabContent(
                    title = stringResource(id = R.string.placeholder_stats_title),
                    subtitle = stringResource(id = R.string.placeholder_stats_subtitle),
                    badgeIconRes = R.drawable.ic_nav_stats,
                    policyNote = null,
                    onBackHome = { onSelectTab(HomeTab.HOME) },
                )

                HomeTab.SETTINGS -> SettingsTabContent(
                    state = state,
                    onRetryBackendSync = onRetryBackendSync,
                    onLogoutClick = onLogoutClick,
                )
            }
        }
    }
}

@Composable
private fun HomeDashboardTab(
    state: HomeUiState,
    onAvatarClick: () -> Unit,
    onOpenLocker: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenAiRequest: () -> Unit,
    onRetryBackendSync: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
        // A. Header: Dynamic Greeting, App Title, Circular User Avatar
        HomeHeader(
            greeting = state.greeting,
            onAvatarClick = onAvatarClick,
        )

        Spacer(modifier = Modifier.height(18.dp))

        // B. Hero Card — Capybara Mood
        CapybaraHeroCard(state = state.capybaraMoodState)

        Spacer(modifier = Modifier.height(18.dp))

        // C. Protection Status Card
        ProtectionStatusCard(
            state = state.protectionStatusState,
            onCardClick = onOpenLocker,
            onRetryClick = onRetryBackendSync,
        )

        Spacer(modifier = Modifier.height(22.dp))

        // D. Time Bank Card
        TimeBankCard(
            state = state.timeBankState,
            onOpenTimeBankClick = onOpenStats,
        )

        Spacer(modifier = Modifier.height(22.dp))

        // E. Quick Actions
        QuickActionsSection(
            onAppLockerClick = onOpenLocker,
            onAiRequestClick = onOpenAiRequest,
        )

        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun HomeHeader(
    greeting: TimeOfDayGreeting,
    onAvatarClick: () -> Unit,
) {
    val greetingRes = when (greeting) {
        TimeOfDayGreeting.MORNING -> R.string.greeting_morning
        TimeOfDayGreeting.AFTERNOON -> R.string.greeting_afternoon
        TimeOfDayGreeting.EVENING -> R.string.greeting_evening
        TimeOfDayGreeting.NIGHT -> R.string.greeting_night
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(id = greetingRes),
                color = KancingoColors.DashboardTextSecondary,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(id = R.string.app_name),
                color = KancingoColors.DashboardTextPrimary,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(KancingoColors.ForestGreen)
                .clickable(
                    role = Role.Button,
                    onClickLabel = stringResource(id = R.string.cd_user_avatar),
                    onClick = onAvatarClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_user_avatar),
                contentDescription = stringResource(id = R.string.cd_user_avatar),
                tint = KancingoColors.WarmWhite,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun PlaceholderTabContent(
    title: String,
    subtitle: String,
    @DrawableRes badgeIconRes: Int,
    policyNote: String?,
    onBackHome: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 22.dp),
    ) {
        Text(
            text = title,
            color = KancingoColors.DashboardTextPrimary,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp,
        )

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
                            painter = painterResource(id = badgeIconRes),
                            contentDescription = null,
                            tint = KancingoColors.ForestGreen,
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
                    text = subtitle,
                    color = KancingoColors.DashboardTextSecondary,
                    fontSize = 14.5.sp,
                    lineHeight = 21.sp,
                )

                if (!policyNote.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = KancingoColors.SageGreenSurface,
                        border = BorderStroke(1.dp, KancingoColors.SageGreen),
                    ) {
                        Text(
                            text = policyNote,
                            color = KancingoColors.SageGreenText,
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                OutlinedButton(
                    onClick = onBackHome,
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

@Composable
private fun SettingsTabContent(
    state: HomeUiState,
    onRetryBackendSync: () -> Unit,
    onLogoutClick: () -> Unit,
) {
    val displayName = state.user?.resolvedDisplayName
        ?: stringResource(id = R.string.home_welcome_fallback_name)
    val emailText = state.user?.email
        ?: stringResource(id = R.string.home_value_unavailable)
    val providerText = state.user?.providerDisplayName
        ?: stringResource(id = R.string.home_value_unavailable)
    val backendUser = state.backendUser
    val showPolicyCard = backendUser != null ||
        state.isSyncingBackend ||
        !state.backendSyncError.isNullOrBlank()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 22.dp),
    ) {
        KancingoBrandHeader()

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = stringResource(id = R.string.home_welcome_title, displayName),
            color = KancingoColors.DashboardTextPrimary,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.3).sp,
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = stringResource(id = R.string.settings_subtitle),
            color = KancingoColors.DashboardTextSecondary,
            fontSize = 14.5.sp,
            lineHeight = 21.sp,
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Account Details Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = KancingoColors.SurfaceWhite,
            border = BorderStroke(1.dp, KancingoColors.DashboardCardBorder),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.home_label_email).uppercase(),
                    color = KancingoColors.AuthTextHint,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.6.sp,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = emailText,
                    color = KancingoColors.DashboardTextPrimary,
                    fontSize = 15.5.sp,
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 16.dp),
                    thickness = 1.dp,
                    color = KancingoColors.DashboardCardBorder,
                )

                Text(
                    text = stringResource(id = R.string.home_label_provider).uppercase(),
                    color = KancingoColors.AuthTextHint,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.6.sp,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = KancingoColors.SageGreenSurface,
                    border = BorderStroke(1.dp, KancingoColors.SageGreen),
                ) {
                    Text(
                        text = providerText,
                        color = KancingoColors.SageGreenText,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
            }
        }

        // Backend Policy Limits Card (synced from FastAPI GET /api/v1/users/me)
        if (showPolicyCard) {
            Spacer(modifier = Modifier.height(16.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = KancingoColors.SurfaceWhite,
                border = BorderStroke(1.dp, KancingoColors.DashboardCardBorder),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.home_label_policy_limits).uppercase(),
                        color = KancingoColors.AuthTextHint,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.6.sp,
                    )

                    if (state.isSyncingBackend) {
                        Spacer(modifier = Modifier.height(10.dp))
                        CircularProgressIndicator(
                            color = KancingoColors.ForestGreen,
                            strokeWidth = 2.2.dp,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val summaryText = when {
                        backendUser != null -> {
                            val limits = backendUser.policyLimits
                            stringResource(
                                id = R.string.home_policy_limits_summary,
                                limits.maxApprovedMinutes,
                                limits.maxRequestedMinutes,
                                limits.maxRequestsPerHour,
                                limits.maxRequestsPerDay,
                                limits.evidenceRetentionDays,
                            )
                        }

                        !state.backendSyncError.isNullOrBlank() -> state.backendSyncError

                        else -> stringResource(id = R.string.backend_sync_loading_message)
                    }

                    Text(
                        text = summaryText,
                        color = KancingoColors.DashboardTextPrimary,
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                    )

                    if (!state.isSyncingBackend && !state.backendSyncError.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = onRetryBackendSync,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.2.dp, KancingoColors.EarthBrown),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = KancingoColors.SurfaceWhite,
                                contentColor = KancingoColors.EarthBrown,
                            ),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = stringResource(id = R.string.backend_sync_action_retry),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Logout Button
        OutlinedButton(
            onClick = onLogoutClick,
            enabled = !state.isLoggingOut,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.2.dp, KancingoColors.EarthBrown),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = KancingoColors.SurfaceWhite,
                contentColor = KancingoColors.EarthBrown,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
        ) {
            if (state.isLoggingOut) {
                CircularProgressIndicator(
                    color = KancingoColors.EarthBrown,
                    strokeWidth = 2.2.dp,
                    modifier = Modifier.size(20.dp),
                )
            } else {
                Text(
                    text = stringResource(id = R.string.action_logout),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@Preview(name = "Home Dashboard (Policy Synced)", showSystemUi = true)
@Composable
private fun HomeDashboardPreview() {
    KancingoTheme {
        HomeScreen(
            state = HomeUiState(
                isCheckingSession = false,
                greeting = TimeOfDayGreeting.MORNING,
                user = AuthUser(
                    uid = "preview-uid",
                    email = "pengguna@kancingo.app",
                    isEmailVerified = true,
                    displayName = "Budi Santoso",
                    providerId = AuthUser.PROVIDER_GOOGLE,
                ),
                backendUser = UserMeDto(
                    id = "preview-id",
                    firebaseUid = "preview-uid",
                    createdAt = "2026-12-23T00:00:00Z",
                    updatedAt = "2026-12-23T00:00:00Z",
                    policyLimits = PolicyLimitsDto(
                        maxRequestedMinutes = 30,
                        maxApprovedMinutes = 15,
                        maxRequestsPerHour = 5,
                        maxRequestsPerDay = 10,
                        evidenceRetentionDays = 30,
                    ),
                ),
            ),
            onSelectTab = {},
            onOpenAiRequest = {},
            onRetryBackendSync = {},
            onLogoutClick = {},
        )
    }
}
