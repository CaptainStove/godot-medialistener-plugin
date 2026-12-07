package com.scripturetool.medialistener

import org.godotengine.godot.Godot
import org.godotengine.godot.plugin.GodotPlugin
import org.godotengine.godot.plugin.UsedByGodot

class MediaListenerPlugin(godot: Godot) : GodotPlugin(godot) {

    override fun getPluginName(): String = "MediaListener"

    @UsedByGodot
    fun is_access_granted(): Boolean = MediaNotificationService.isAccessGranted(activity.applicationContext)

    @UsedByGodot
    fun open_access_settings() {
        val context = activity.applicationContext
        context.startActivity(
            MediaNotificationService.accessSettingsIntent(context).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    @UsedByGodot
    fun drain_events(): String = EventLog(activity.applicationContext).drainJson()
}
