package com.matijasokol.notes.ui.components

expect class Toast {

    fun show(message: String, duration: ToastDuration = ToastDuration.SHORT)
}

enum class ToastDuration {
    SHORT,
    LONG,
}
