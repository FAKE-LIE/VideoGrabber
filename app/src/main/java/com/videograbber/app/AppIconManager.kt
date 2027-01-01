package com.videograbber.app

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import com.videograbber.app.data.AppStorage
import com.videograbber.app.domain.model.AppIconStyle

object AppIconManager {
    fun apply(context: Context, style: AppIconStyle) {
        val appContext = context.applicationContext
        val packageManager = appContext.packageManager
        val packageName = appContext.packageName

        // Enable the selected alias first so a launcher icon always exists.
        setEnabled(
            packageManager = packageManager,
            component = componentName(packageName, style),
            enabled = true,
        )
        AppIconStyle.entries
            .filter { it != style }
            .forEach { other ->
                setEnabled(
                    packageManager = packageManager,
                    component = componentName(packageName, other),
                    enabled = false,
                )
            }
    }

    internal fun componentName(packageName: String, style: AppIconStyle): ComponentName {
        val classPackage = MainActivity::class.java.name.substringBeforeLast('.')
        return ComponentName(packageName, "$classPackage.${style.aliasSimpleName}")
    }

    private fun setEnabled(
        packageManager: PackageManager,
        component: ComponentName,
        enabled: Boolean,
    ) {
        val desired = if (enabled) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } else {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        if (packageManager.getComponentEnabledSetting(component) != desired) {
            packageManager.setComponentEnabledSetting(
                component,
                desired,
                PackageManager.DONT_KILL_APP,
            )
        }
    }
}

class AppIconUpdateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val settings = AppStorage(context).loadSettings()
        AppIconManager.apply(context, settings.appIconStyle)
    }
}
