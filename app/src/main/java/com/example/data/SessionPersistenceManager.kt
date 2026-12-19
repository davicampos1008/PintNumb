package com.example.data

import android.content.Context

data class CanvasResumeState(
    val selectedColorNumber: Int = 1,
    val scale: Float = 1f,
    val normalizedPanX: Float = 0f,
    val normalizedPanY: Float = 0f,
    val hideCompletedColors: Boolean = true
)

/**
 * Lightweight, non-blocking session & painting progress persistence using SharedPreferences.apply().
 *
 * Ensures that if the user switches apps, closes the app, or installs an in-place APK update:
 * 1. They return straight to the exact last artwork they were painting.
 * 2. Their exact selected color, zoom level, pan position, and every tapped region are preserved.
 * 3. All writes are asynchronous (`apply()`), so painting stays silky smooth at 60fps.
 */
class SessionPersistenceManager(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // ==================== SESSION MODE & NAVIGATION ====================

    fun isGuestModeSaved(): Boolean = prefs.getBoolean(KEY_GUEST_MODE, false)

    fun setGuestModeSaved(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_GUEST_MODE, enabled).apply()
    }

    /** Returns null if user hasn't picked a manual theme yet, or explicit true/false for Dark/Light mode. */
    fun getDarkThemePreference(): Boolean? {
        return if (prefs.contains(KEY_DARK_THEME_ENABLED)) {
            prefs.getBoolean(KEY_DARK_THEME_ENABLED, false)
        } else {
            null
        }
    }

    fun setDarkThemePreference(isDark: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_THEME_ENABLED, isDark).apply()
    }

    fun getLastActiveArtworkId(userId: String): String? =
        prefs.getString(userKey(userId, "last_artwork_id"), null)?.takeIf { it.isNotBlank() }

    fun setLastActiveArtworkId(userId: String, artworkId: String?) {
        val editor = prefs.edit()
        if (artworkId.isNullOrBlank()) {
            editor.remove(userKey(userId, "last_artwork_id"))
        } else {
            editor.putString(userKey(userId, "last_artwork_id"), artworkId)
        }
        editor.apply()
    }

    fun getLastActiveTab(userId: String): String? =
        prefs.getString(userKey(userId, "last_tab"), null)

    fun setLastActiveTab(userId: String, tabName: String) {
        prefs.edit().putString(userKey(userId, "last_tab"), tabName).apply()
    }

    // ==================== EXACT CANVAS RESUME STATE ====================

    fun getCanvasResumeState(userId: String, artworkId: String): CanvasResumeState {
        val prefix = artworkKey(userId, artworkId)
        return CanvasResumeState(
            selectedColorNumber = prefs.getInt("${prefix}_color", 1).coerceAtLeast(1),
            scale = prefs.getFloat("${prefix}_scale", 1f).coerceIn(1f, 10f),
            normalizedPanX = prefs.getFloat("${prefix}_panx", 0f).coerceIn(-6f, 6f),
            normalizedPanY = prefs.getFloat("${prefix}_pany", 0f).coerceIn(-6f, 6f),
            hideCompletedColors = prefs.getBoolean("${prefix}_hide_done", true)
        )
    }

    fun saveCanvasResumeState(userId: String, artworkId: String, state: CanvasResumeState) {
        val prefix = artworkKey(userId, artworkId)
        prefs.edit()
            .putInt("${prefix}_color", state.selectedColorNumber.coerceAtLeast(1))
            .putFloat("${prefix}_scale", state.scale.coerceIn(1f, 10f))
            .putFloat("${prefix}_panx", state.normalizedPanX.coerceIn(-6f, 6f))
            .putFloat("${prefix}_pany", state.normalizedPanY.coerceIn(-6f, 6f))
            .putBoolean("${prefix}_hide_done", state.hideCompletedColors)
            .apply()
    }

    fun clearCanvasResumeState(userId: String, artworkId: String) {
        val prefix = artworkKey(userId, artworkId)
        prefs.edit()
            .remove("${prefix}_color")
            .remove("${prefix}_scale")
            .remove("${prefix}_panx")
            .remove("${prefix}_pany")
            .remove("${prefix}_hide_done")
            .apply()
    }

    // ==================== INSTANT LOCAL PAINT FILL MIRROR ====================

    fun getLocalFilledRegions(userId: String, artworkId: String): Set<Int>? {
        val key = "${artworkKey(userId, artworkId)}_fills"
        if (!prefs.contains(key)) return null
        val raw = prefs.getString(key, "").orEmpty()
        if (raw.isBlank()) return emptySet()
        return raw.split(',').mapNotNull { it.toIntOrNull() }.toSet()
    }

    fun saveLocalFilledRegions(userId: String, artworkId: String, regions: Set<Int>) {
        val key = "${artworkKey(userId, artworkId)}_fills"
        val encoded = if (regions.isEmpty()) {
            ""
        } else {
            val arr = IntArray(regions.size)
            var idx = 0
            for (v in regions) arr[idx++] = v
            arr.sort()
            arr.joinToString(",")
        }
        prefs.edit().putString(key, encoded).apply()
    }

    fun clearLocalFilledRegions(userId: String, artworkId: String) {
        val key = "${artworkKey(userId, artworkId)}_fills"
        prefs.edit().remove(key).apply()
    }

    fun loadAllLocalFilledMirrors(userId: String): Map<String, Set<Int>> {
        val prefix = "u_${userId}_art_"
        val suffix = "_fills"
        val result = HashMap<String, Set<Int>>()
        for ((k, v) in prefs.all) {
            if (k.startsWith(prefix) && k.endsWith(suffix) && v is String) {
                val artId = k.removePrefix(prefix).removeSuffix(suffix)
                if (artId.isNotBlank() && v.isNotBlank()) {
                    val parsed = v.split(',').mapNotNull { it.toIntOrNull() }.toSet()
                    if (parsed.isNotEmpty()) {
                        result[artId] = parsed
                    }
                }
            }
        }
        return result
    }

    private fun userKey(userId: String, field: String): String = "u_${userId}_$field"
    private fun artworkKey(userId: String, artworkId: String): String = "u_${userId}_art_$artworkId"

    companion object {
        private const val PREFS_NAME = "pintanum_session_persistence"
        private const val KEY_GUEST_MODE = "guest_mode_active"
        private const val KEY_DARK_THEME_ENABLED = "dark_theme_enabled"
    }
}
