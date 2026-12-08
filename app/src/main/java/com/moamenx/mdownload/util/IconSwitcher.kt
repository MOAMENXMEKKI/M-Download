package com.moamenx.mdownload.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.moamenx.mdownload.data.Prefs

/**
 * Android has no API to change a launcher icon directly. The supported way is one
 * activity-alias per icon, each with its own MAIN/LAUNCHER filter, and enabling exactly
 * one of them. Some launchers cache the old icon until the shortcut is re-added.
 */
object IconSwitcher {

    val variants = listOf(
        "maroon_a", "maroon_b", "mint_arrow",
        "monoline_mint", "monoline_lightblue", "integrated_mint", "integrated_lightblue"
    )

    private fun componentFor(name: String): String {
        val camel = name.split('_').joinToString("") { part ->
            part.replaceFirstChar { it.uppercase() }
        }
        return "com.moamenx.mdownload.Icon$camel"
    }

    fun apply(context: Context, name: String) {
        val chosen = if (name in variants) name else "maroon_a"
        variants.forEach { variant ->
            val component = ComponentName(context.packageName, componentFor(variant))
            val desired = if (variant == chosen) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            val current = runCatching {
                context.packageManager.getComponentEnabledSetting(component)
            }.getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
            if (current != desired) {
                runCatching {
                    context.packageManager.setComponentEnabledSetting(
                        component,
                        desired,
                        PackageManager.DONT_KILL_APP
                    )
                }
            }
        }
        Prefs.iconName = chosen
    }
}
