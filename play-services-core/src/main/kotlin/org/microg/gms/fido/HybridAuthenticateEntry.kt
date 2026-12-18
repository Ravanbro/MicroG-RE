/*
 * Copyright (C) 2026 Morphe.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.microg.gms.fido

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import org.microg.gms.common.Constants

/**
 * Keeps MicroG RE's FIDO hybrid link handler in line with whether stock Play Services is
 * available to handle passkey QR codes.
 *
 * The activity is disabled by default in the manifest. It is only enabled when stock Google
 * Play Services is not installed (or is disabled), so scanning a passkey QR code does not show
 * an app picker on devices that have both apps.
 */
object HybridAuthenticateEntry {
    private const val TAG = "HybridAuthEntry"
    private const val ACTIVITY = "org.microg.gms.fido.core.ui.hybrid.HybridAuthenticateActivity"

    @JvmStatic
    fun sync(context: Context) {
        try {
            val pm = context.packageManager
            val component = ComponentName(context, ACTIVITY)
            val desired = if (shouldHandleFidoLinks(context, pm)) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            val current = pm.getComponentEnabledSetting(component)
            if (current == desired) return
            if (desired == PackageManager.COMPONENT_ENABLED_STATE_DISABLED &&
                current == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
            ) return
            pm.setComponentEnabledSetting(component, desired, PackageManager.DONT_KILL_APP)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to update FIDO hybrid link handler", e)
        }
    }

    private fun shouldHandleFidoLinks(context: Context, pm: PackageManager): Boolean {
        if (context.packageName == Constants.GOOGLE_GMS_PACKAGE_NAME) return true
        return try {
            !pm.getApplicationInfo(Constants.GOOGLE_GMS_PACKAGE_NAME, 0).enabled
        } catch (e: PackageManager.NameNotFoundException) {
            true
        }
    }
}

class HybridAuthenticatePackageReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val packageName = intent?.data?.schemeSpecificPart ?: return
        if (packageName == Constants.GOOGLE_GMS_PACKAGE_NAME || packageName == context.packageName) {
            HybridAuthenticateEntry.sync(context)
        }
    }
}
