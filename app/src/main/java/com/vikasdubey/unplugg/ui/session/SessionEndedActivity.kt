package com.vikasdubey.unplugg.ui.session

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.vikasdubey.unplugg.MainActivity
import com.vikasdubey.unplugg.service.SessionTracker
import com.vikasdubey.unplugg.ui.theme.UnpluggTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class SessionEndedActivity : ComponentActivity() {

    @Inject lateinit var sessionTracker: SessionTracker

    private var packageNameState by mutableStateOf("")
    private var canExtendState by mutableStateOf(true)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyIntent(intent)

        setContent {
            UnpluggTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val appName = remember(packageNameState) { resolveAppName(packageNameState) }
                    SessionEndedScreen(
                        appName = appName,
                        canExtend = canExtendState,
                        onImDone = {
                            val homeIntent = Intent(this, MainActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            startActivity(homeIntent)
                            finish()
                        },
                        onFiveMoreMinutes = {
                            sessionTracker.onSessionExtended(packageNameState)
                            // finish() alone doesn't reliably resurface the tracked app's task
                            // (it can fall back to whatever Unplugg activity was last active
                            // instead), so explicitly bring the tracked app back to front.
                            packageManager.getLaunchIntentForPackage(packageNameState)?.let { launchIntent ->
                                startActivity(launchIntent)
                            }
                            finish()
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        applyIntent(intent)
    }

    private fun applyIntent(intent: Intent) {
        packageNameState = intent.getStringExtra(EXTRA_PACKAGE_NAME).orEmpty()
        canExtendState = intent.getBooleanExtra(EXTRA_CAN_EXTEND, true)
    }

    private fun resolveAppName(packageName: String): String = runCatching {
        packageManager.getApplicationInfo(packageName, 0).loadLabel(packageManager).toString()
    }.getOrDefault(packageName)

    companion object {
        const val EXTRA_PACKAGE_NAME = "extra_package_name"
        const val EXTRA_CAN_EXTEND = "extra_can_extend"
    }
}
