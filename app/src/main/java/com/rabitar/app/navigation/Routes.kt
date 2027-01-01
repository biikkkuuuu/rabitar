package com.rabitar.app.navigation

object RabitarRoutes {
    const val MAIN_TABS = "main/tabs"
    const val SETTINGS_PROFILE = "settings/profile"
    const val SETTINGS_VISIBILITY = "settings/visibility"
    const val SETTINGS_AUTO_APPLY = "settings/auto-apply"
    const val SETTINGS_WHATSAPP = "settings/whatsapp"
    const val SETTINGS_NOTIFICATIONS = "settings/notifications"
    const val SETTINGS_CHAT = "settings/chat"
    const val SETTINGS_SUPPORT = "settings/support"
    const val SETTINGS_SUPPORT_BUG = "settings/support/bug"
    const val SETTINGS_SUPPORT_FEEDBACK = "settings/support/feedback"
    const val SETTINGS_ACCOUNT = "settings/account"
    const val APPLICATION_DETAIL = "application/detail/{appId}"

    fun applicationDetail(appId: String): String = "application/detail/$appId"
}
