package com.kancingo.app.ui.home

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kancingo.app.data.session.AppBackendSessionStore
import com.kancingo.app.ui.theme.KancingoTheme

/**
 * Placeholder destination for the AI Request quick action until AI approval workflows are implemented.
 */
class AiRequestPlaceholderActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )

        setContent {
            KancingoTheme {
                val session by AppBackendSessionStore.instance.session.collectAsStateWithLifecycle()
                AiRequestPlaceholderScreen(
                    policyLimits = session?.policyLimits,
                    onNavigateBack = ::finish,
                )
            }
        }
    }

    companion object {
        fun createIntent(context: Context): Intent =
            Intent(context, AiRequestPlaceholderActivity::class.java)
    }
}
