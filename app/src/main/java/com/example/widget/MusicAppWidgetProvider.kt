package com.example.widget

import android.content.Context
import android.content.Intent
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MusicAppWidgetProvider : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MusicGlanceWidget()

    private val scope = CoroutineScope(Dispatchers.Default)

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action
        
        if (action == "com.example.action.PLAY_PAUSE" || action == "com.example.action.NEXT" || action == "com.example.action.PREVIOUS") {
            val forwardIntent = Intent(action).apply {
                setPackage(context.packageName)
            }
            context.sendBroadcast(forwardIntent)
        } else if (action == "com.example.action.UPDATE_WIDGET") {
            val title = intent.getStringExtra("title") ?: "Not Playing"
            val artist = intent.getStringExtra("artist") ?: ""
            val isPlaying = intent.getBooleanExtra("isPlaying", false)
            val artworkUri = intent.getStringExtra("artworkUri") ?: ""
            val artworkResId = intent.getIntExtra("artworkResId", 0)

            scope.launch {
                try {
                    val manager = GlanceAppWidgetManager(context)
                    val glanceIds = manager.getGlanceIds(MusicGlanceWidget::class.java)
                    for (glanceId in glanceIds) {
                        updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                            prefs.toMutablePreferences().apply {
                                set(stringPreferencesKey("title"), title)
                                set(stringPreferencesKey("artist"), artist)
                                set(booleanPreferencesKey("isPlaying"), isPlaying)
                                set(stringPreferencesKey("artworkUri"), artworkUri)
                                set(intPreferencesKey("artworkResId"), artworkResId)
                            }
                        }
                        glanceAppWidget.update(context, glanceId)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }
}
