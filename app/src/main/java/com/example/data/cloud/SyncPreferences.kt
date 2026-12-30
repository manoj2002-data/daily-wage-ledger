package com.example.data.cloud

import android.content.Context

object SyncPreferences {
    private const val PREFS_NAME = "loadwage_sync_prefs"
    private const val KEY_TEAM_CODE = "team_group_code"
    private const val KEY_LOCAL_MIGRATED = "local_entries_migrated"

    const val DEFAULT_TEAM_CODE = "main-team"

    private val TEAM_CODE_REGEX = Regex("^[a-zA-Z0-9_\\-]{3,40}$")

    fun sanitizeTeamCode(raw: String): String {
        val cleaned = raw.trim()
            .lowercase()
            .replace(Regex("[^a-z0-9_\\-]"), "-")
            .replace(Regex("-+"), "-")
            .trim('-')
            .take(40)
        return cleaned
    }

    fun isValidTeamCode(code: String): Boolean = TEAM_CODE_REGEX.matches(code)

    fun loadTeamCode(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_TEAM_CODE, DEFAULT_TEAM_CODE) ?: DEFAULT_TEAM_CODE
        return if (isValidTeamCode(saved)) saved else DEFAULT_TEAM_CODE
    }

    fun saveTeamCode(context: Context, code: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TEAM_CODE, code)
            .apply()
    }

    fun isLocalMigrated(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_LOCAL_MIGRATED, false)
    }

    fun markLocalMigrated(context: Context, migrated: Boolean = true) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_LOCAL_MIGRATED, migrated)
            .apply()
    }
}
