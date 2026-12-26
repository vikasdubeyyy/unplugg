package com.vikasdubey.unplugg.service

import android.content.Context
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.WindowManager
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.vikasdubey.unplugg.ui.overlay.DelayOverlay
import com.vikasdubey.unplugg.ui.theme.UnpluggTheme
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DelayOverlayController @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var overlayView: ComposeView? = null
    private var lifecycleOwner: OverlayLifecycleOwner? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    /** Grace period after removal — the overlay's own teardown can trigger a trailing spurious event. */
    private val dismissGraceMs = 500L

    /**
     * True while the overlay window is attached. The overlay's own add/remove can trigger
     * spurious TYPE_WINDOW_STATE_CHANGED events attributed to our own package (overlay windows
     * are tracked by the accessibility framework too) — [SessionTracker] checks this to avoid
     * mistaking that noise for a genuine foreground-app change and re-triggering the gate.
     */
    var isShowing: Boolean = false
        private set

    fun show(packageName: String, onCancel: () -> Unit, onProceed: () -> Unit) {
        if (!Settings.canDrawOverlays(context)) {
            // No "display over other apps" permission granted — fail open rather than blocking forever.
            onProceed()
            return
        }
        dismiss()
        mainHandler.removeCallbacksAndMessages(null)

        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val owner = OverlayLifecycleOwner().apply {
            onCreate()
            onStart()
            onResume()
        }
        lifecycleOwner = owner

        val appLabel = runCatching {
            context.packageManager
                .getApplicationInfo(packageName, 0)
                .loadLabel(context.packageManager)
                .toString()
        }.getOrDefault(packageName)

        val composeView = ComposeView(context).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setContent {
                UnpluggTheme {
                    DelayOverlay(
                        appName = appLabel,
                        onCancel = {
                            dismiss()
                            onCancel()
                        },
                        onProceed = {
                            dismiss()
                            onProceed()
                        }
                    )
                }
            }
        }
        overlayView = composeView

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        windowManager.addView(composeView, params)
        isShowing = true
    }

    /**
     * Tear down the overlay because the user is about to be shown a system permission dialog.
     *
     * Android will not accept a confirmation on a permission dialog while another app is drawing
     * over the screen ("Because an app is obscuring a permission request, Settings can't verify
     * your response"). Our own overlay is such a window, so it has to go before the setup screen
     * sends the user to Settings — otherwise Unplugg blocks the grants it is asking for.
     */
    fun dismissIfShowing() {
        if (isShowing) dismiss()
    }

    private fun dismiss() {
        val view = overlayView ?: return
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        runCatching { windowManager.removeView(view) }
        lifecycleOwner?.onDestroy()
        overlayView = null
        lifecycleOwner = null
        mainHandler.postDelayed({ isShowing = false }, dismissGraceMs)
    }
}
