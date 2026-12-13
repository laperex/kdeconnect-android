/*
 * SPDX-FileCopyrightText: 2018 Philip Cohn-Cort <cliabhach@gmail.com>
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */
package org.kde.kdeconnect.ui

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatDelegate
import androidx.preference.PreferenceManager
import com.google.android.material.color.DynamicColors
import org.kde.kdeconnect.plugins.clipboard.ClipboardFloatingActivity
import org.kde.kdeconnect_tp.R

/**
 * Utilities for working with android [Themes][android.content.res.Resources.Theme].
 */
object ThemeUtil {
    @Suppress("MemberVisibilityCanBePrivate")
    const val LIGHT_MODE: String = "light"
    @Suppress("MemberVisibilityCanBePrivate")
    const val DARK_MODE: String = "dark"
    @Suppress("MemberVisibilityCanBePrivate")
    const val SYSTEM_DEFAULT_MODE: String = "default"
    const val AMOLED_MODE: String = "amoled"
    const val DEFAULT_MODE: String = AMOLED_MODE

    fun getPreferredTheme(context: Context): String =
        PreferenceManager
            .getDefaultSharedPreferences(context)
            .getString(SettingsFragment.KEY_APP_THEME, DEFAULT_MODE)
            ?: DEFAULT_MODE

    fun isAmoledTheme(context: Context): Boolean = getPreferredTheme(context) == AMOLED_MODE

    fun applyTheme(themePref: String) {
        when (themePref) {
            LIGHT_MODE -> {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            }

            DARK_MODE, AMOLED_MODE -> {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            }

            else -> {
                if (themePref == SYSTEM_DEFAULT_MODE) {
                    Log.d("ThemeUtil", "Theme preference set to system default.")
                } else {
                    Log.w("ThemeUtil", "Unknown theme preference: $themePref, falling back to system default.")
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
                } else {
                    AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_AUTO_BATTERY)
                }
            }
        }
    }

    fun applyActivityTheme(activity: Activity) {
        if (activity is ClipboardFloatingActivity) return
        if (isAmoledTheme(activity)) {
            activity.setTheme(R.style.KdeConnectTheme_CatppuccinBlack)
        } else {
            DynamicColors.applyToActivityIfAvailable(activity)
        }
    }

    /**
     * Called when an application is created to apply the selected theme and register lifecycle theming.
     */
    fun setUserPreferredTheme(application: Application) {
        val appTheme = getPreferredTheme(application)
        applyTheme(appTheme)
        application.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityPreCreated(activity: Activity, savedInstanceState: Bundle?) {
                applyActivityTheme(activity)
            }

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityStarted(activity: Activity) = Unit
            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivityStopped(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
    }
}
