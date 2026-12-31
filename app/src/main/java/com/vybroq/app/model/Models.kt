package com.vybroq.app.model

data class Gesture(val name: String, val about: String, val category: String, val mark: String)
data class Automation(val gesture: String, val action: String, val sensitivity: Float, val enabled: Boolean = true)

val gestures = listOf(
    Gesture("Vertical shake", "Shake up and down", "Shake", "↕"),
    Gesture("Horizontal shake", "Shake side to side", "Shake", "↔"),
    Gesture("Forward-back shake", "Push away and pull back", "Shake", "⤢"),
    Gesture("Double shake", "Two quick shakes", "Shake", "≈"),
    Gesture("Triple shake", "Three quick shakes", "Shake", "≋"),
    Gesture("Clockwise circle", "Draw a circle clockwise", "Rotate", "↻"),
    Gesture("Anticlockwise circle", "Draw a circle anticlockwise", "Rotate", "↺"),
    Gesture("Tilt left", "Dip the left edge", "Tilt", "↰"),
    Gesture("Tilt right", "Dip the right edge", "Tilt", "↱"),
    Gesture("Flip phone", "Turn it face down", "Tilt", "⇅"),
    Gesture("Quick lift", "One fast upward move", "Move", "↑"),
    Gesture("Quick drop", "One fast downward move", "Move", "↓"),
    Gesture("Double tap", "Knock twice on the back", "Tap", "••"),
)
val actions = listOf("Toggle flashlight", "Open camera", "Volume up", "Volume down", "Open dialer",
    "Open messages", "Open browser", "Play or pause music", "Next track", "Previous track")
