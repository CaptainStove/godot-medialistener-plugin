# Godot Media Listener Android Plugin

A Kotlin Android library plugin for Godot 4.7/4.8. It uses Android Notification Access and Android MediaSession APIs to persist media-related events in app-private storage.

## API

- `is_access_granted() -> bool`
- `open_access_settings()`
- `drain_events() -> String`, containing a JSON array

Each event has:

```json
{
  "t": 1760000000,
  "package": "com.example.music",
  "title": "Track",
  "artist": "Artist",
  "album": "Album",
  "duration_ms": 180000,
  "position_ms": 42000,
  "playing": true
}
```

## Project layout

The plugin module outputs `medialistener/build/outputs/aar/medialistener-release.aar`.

Place the matching Godot Android library at:

```text
medialistener/libs/godot-lib.4.8.aar
```

For a Godot 4.7 build, rename/copy the matching release AAR to `godot-lib.4.7.aar` and update `medialistener/build.gradle.kts` or use a Gradle property.

## Build

```bash
./gradlew :medialistener:assembleRelease
```

Copy the generated AAR to the Godot project:

```text
android/plugins/medialistener.aar
android/plugins/MediaListener.gdap
```

Export with **Gradle Build** enabled and the plugin enabled in Android export settings.

## Godot usage

```gdscript
var media_listener

func _ready():
    if Engine.has_singleton("MediaListener"):
        media_listener = Engine.get_singleton("MediaListener")

func sync_events():
    if media_listener == null:
        return
    var raw = media_listener.drain_events()
    var events = JSON.parse_string(raw)
    if typeof(events) == TYPE_ARRAY:
        for event in events:
            print(event)

func open_notification_access():
    if media_listener != null:
        media_listener.open_access_settings()

func _notification(what):
    if what == NOTIFICATION_APPLICATION_RESUMED:
        sync_events()
```

## Permissions

Notification access is a special Android setting and cannot be granted silently. Call `open_access_settings()` and let the user enable `MediaListener` for the app.

Android may stop the listener after force-stopping the app or revoking notification access.
