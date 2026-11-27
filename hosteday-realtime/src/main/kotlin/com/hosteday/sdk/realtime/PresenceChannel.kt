package com.hosteday.sdk.realtime

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.*

class PresenceChannel(
    name: String,
    client: HostedayRealtimeClient,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Default)
) : HostedayChannel(name, client) {

    private val _members = MutableStateFlow<List<JsonObject>>(emptyList())
    val members: StateFlow<List<JsonObject>> = _members.asStateFlow()

    @Volatile
    var isSubscribed: Boolean = false
        private set

    private val presenceMembersListListeners = mutableListOf<(List<JsonObject>) -> Unit>()
    private val memberAddedListeners = mutableListOf<(JsonObject) -> Unit>()
    private val memberRemovedListeners = mutableListOf<(JsonObject) -> Unit>()

    init {
        bind("pusher:subscription_succeeded") { data ->
            handleSubscriptionSucceeded(data)
        }
        bind("pusher:member_added") { data ->
            handleMemberAdded(data)
        }
        bind("pusher:member_removed") { data ->
            handleMemberRemoved(data)
        }
    }

    fun listenPresenceMembersList(callback: (List<JsonObject>) -> Unit) {
        synchronized(presenceMembersListListeners) {
            presenceMembersListListeners.add(callback)
        }
        val current = _members.value
        if (current.isNotEmpty()) {
            scope.launch {
                callback(current)
            }
        }
    }

    fun listenPresenceMemberAdded(callback: (JsonObject) -> Unit) {
        synchronized(memberAddedListeners) {
            memberAddedListeners.add(callback)
        }
    }

    fun listenPresenceMemberRemoved(callback: (JsonObject) -> Unit) {
        synchronized(memberRemovedListeners) {
            memberRemovedListeners.add(callback)
        }
    }

    private fun handleSubscriptionSucceeded(data: JsonObject) {
        val membersList = mutableListOf<JsonObject>()
        val presenceElement = data["presence"]
        val presenceObj = when (presenceElement) {
            is JsonObject -> presenceElement
            is JsonPrimitive -> if (presenceElement.isString) {
                try { Json.parseToJsonElement(presenceElement.content).jsonObject } catch (_: Exception) { data }
            } else data
            else -> data
        }

        val hashElement = presenceObj["hash"]
        val hashObj = when (hashElement) {
            is JsonObject -> hashElement
            is JsonPrimitive -> if (hashElement.isString) {
                try { Json.parseToJsonElement(hashElement.content).jsonObject } catch (_: Exception) { null }
            } else null
            else -> null
        }

        if (hashObj != null) {
            for ((id, memberData) in hashObj) {
                if (memberData is JsonObject) {
                    membersList.add(buildJsonObject {
                        put("id", id)
                        put("info", memberData)
                    })
                } else {
                    membersList.add(buildJsonObject {
                        put("id", id)
                        put("info", buildJsonObject { put("value", memberData) })
                    })
                }
            }
        } else {
            val idsArr = presenceObj["ids"] as? JsonArray
            idsArr?.forEach { element ->
                if (element is JsonObject) {
                    membersList.add(element)
                } else if (element is JsonPrimitive) {
                    membersList.add(buildJsonObject { put("id", element.content) })
                }
            }
        }

        _members.value = membersList
        isSubscribed = true

        synchronized(presenceMembersListListeners) {
            presenceMembersListListeners.forEach { cb ->
                scope.launch { cb(membersList) }
            }
        }
    }

    private fun handleMemberAdded(data: JsonObject) {
        val addedId = data["id"]?.jsonPrimitive?.contentOrNull
            ?: data["user_id"]?.jsonPrimitive?.contentOrNull
        val newMembers = _members.value.toMutableList()
        if (addedId != null) {
            newMembers.removeAll { member ->
                val id = member["id"]?.jsonPrimitive?.contentOrNull
                    ?: member["user_id"]?.jsonPrimitive?.contentOrNull
                id == addedId
            }
        }
        newMembers.add(data)
        _members.value = newMembers

        synchronized(memberAddedListeners) {
            memberAddedListeners.forEach { cb ->
                scope.launch { cb(data) }
            }
        }
        synchronized(presenceMembersListListeners) {
            presenceMembersListListeners.forEach { cb ->
                scope.launch { cb(newMembers) }
            }
        }
    }

    private fun handleMemberRemoved(data: JsonObject) {
        val memberId = data["id"]?.jsonPrimitive?.contentOrNull
            ?: data["user_id"]?.jsonPrimitive?.contentOrNull

        if (memberId != null) {
            val newMembers = _members.value.filterNot { member ->
                val id = member["id"]?.jsonPrimitive?.contentOrNull ?: member["user_id"]?.jsonPrimitive?.contentOrNull
                id == memberId
            }
            _members.value = newMembers
            synchronized(presenceMembersListListeners) {
                presenceMembersListListeners.forEach { cb ->
                    scope.launch { cb(newMembers) }
                }
            }
        }

        synchronized(memberRemovedListeners) {
            memberRemovedListeners.forEach { cb ->
                scope.launch { cb(data) }
            }
        }
    }

    override fun clearListeners() {
        super.clearListeners()
        isSubscribed = false
        _members.value = emptyList()
        synchronized(presenceMembersListListeners) { presenceMembersListListeners.clear() }
        synchronized(memberAddedListeners) { memberAddedListeners.clear() }
        synchronized(memberRemovedListeners) { memberRemovedListeners.clear() }
    }
}
