package com.vikasdubey.unplugg.ui.blocked

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.vikasdubey.unplugg.ui.theme.UnpluggTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class BlockedScreenActivity : ComponentActivity() {

    private var packageNameState by mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        packageNameState = intent.getStringExtra(EXTRA_PACKAGE_NAME).orEmpty()

        setContent {
            UnpluggTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    BlockedScreen(packageName = packageNameState, onBack = { finish() })
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        packageNameState = intent.getStringExtra(EXTRA_PACKAGE_NAME).orEmpty()
    }

    companion object {
        const val EXTRA_PACKAGE_NAME = "extra_package_name"
    }
}
