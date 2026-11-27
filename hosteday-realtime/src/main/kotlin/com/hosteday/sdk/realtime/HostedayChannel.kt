package com.hosteday.sdk.realtime

import kotlinx.serialization.json.JsonObject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

open class HostedayChannel(
    val name: String,
    protected val client: HostedayRealtimeClient
) {
    private val listeners = ConcurrentHashMap<String, CopyOnWriteArrayList<(JsonObject) -> Unit>>()

    val isPrivate: Boolean
        get() = name.startsWith("private-") && !isPresence

    val isPresence: Boolean
        get() = name.startsWith("presence-")

    val isEncrypted: Boolean
        get() = name.startsWith("private-encrypted-")

    val isPublic: Boolean
        get() = !name.startsWith("private-") && !name.startsWith("presence-")

    fun bind(eventName: String, callback: (JsonObject) -> Unit) {
        val list = listeners.computeIfAbsent(eventName) { CopyOnWriteArrayList() }
        list.add(callback)
    }

    fun unbind(eventName: String) {
        listeners.remove(eventName)
    }

    internal open fun clearListeners() {
        listeners.clear()
    }

    fun whisper(eventName: String, data: JsonObject) {
        val eventWithPrefix = if (eventName.startsWith("client-")) eventName else "client-$eventName"
        client.sendEvent(eventWithPrefix, name, data)
    }

    internal open fun onEvent(eventName: String, data: JsonObject) {
        listeners[eventName]?.forEach { callback ->
            try {
                callback(data)
            } catch (_: Exception) {
            }
        }
    }
}
