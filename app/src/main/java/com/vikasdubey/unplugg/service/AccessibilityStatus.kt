package com.vikasdubey.unplugg.service

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.view.accessibility.AccessibilityManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Whether Unplugg's accessibility service is actually enabled.
 *
 * Read through [AccessibilityManager] rather than by parsing the `enabled_accessibility_services`
 * secure setting — the manager reflects services the framework has really bound, which is what
 * session limits and the launch delay depend on.
 */
@Singleton
class AccessibilityStatus @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun isEnabled(): Boolean {
        val manager =
            context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
                ?: return false
        return manager
            .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { it.resolveInfo.serviceInfo.packageName == context.packageName }
    }
}
