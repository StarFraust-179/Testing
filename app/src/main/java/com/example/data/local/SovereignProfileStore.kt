package com.example.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val PREFS_PROFILE = "neo_arcade_sovereign_profile"
private const val KEY_PILOT_HANDLE = "sovereign_pilot_handle"

class SovereignProfileStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_PROFILE, Context.MODE_PRIVATE)

    private val _pilotHandle = MutableStateFlow(
        prefs.getString(KEY_PILOT_HANDLE, "NeoPilot")?.takeIf { it.isNotBlank() } ?: "NeoPilot"
    )
    val pilotHandle: StateFlow<String> = _pilotHandle.asStateFlow()

    fun updatePilotHandle(handle: String): String {
        val clean = handle.trim().take(36).ifBlank { "NeoPilot" }
        prefs.edit().putString(KEY_PILOT_HANDLE, clean).apply()
        _pilotHandle.value = clean
        return clean
    }
}
