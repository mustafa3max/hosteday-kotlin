package com.hosteday.sdk.sample.features.live_bidding.viewmodels

import android.util.Log
import androidx.lifecycle.viewModelScope
import com.hosteday.sdk.core.Hosteday
import com.hosteday.sdk.core.exceptions.HostedayException
import com.hosteday.sdk.core.http.HostedayFilter
import com.hosteday.sdk.realtime.HostedayRealtimeClient
import com.hosteday.sdk.realtime.PresenceChannel
import com.hosteday.sdk.realtime.RealtimeConnectionState
import com.hosteday.sdk.sample.core.localization.AppStrings
import com.hosteday.sdk.sample.core.viewmodels.BaseHostedayViewModel
import com.hosteday.sdk.sample.features.live_bidding.models.AuctionModel
import com.hosteday.sdk.sample.features.live_bidding.models.BidEventModel
import com.hosteday.sdk.sample.features.live_bidding.models.BidderModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.*
import java.text.SimpleDateFormat
import java.util.*

class LiveBiddingViewModel : BaseHostedayViewModel() {

    private val _auctions = MutableStateFlow<List<AuctionModel>>(emptyList())
    val auctions: StateFlow<List<AuctionModel>> = _auctions.asStateFlow()

    private val _activeAuction = MutableStateFlow<AuctionModel?>(null)
    val activeAuction: StateFlow<AuctionModel?> = _activeAuction.asStateFlow()

    private val _currentHighBid = MutableStateFlow(1000.0)
    val currentHighBid: StateFlow<Double> = _currentHighBid.asStateFlow()

    private val _remainingSeconds = MutableStateFlow(0L)
    val remainingSeconds: StateFlow<Long> = _remainingSeconds.asStateFlow()

    private val _bidders = MutableStateFlow<List<BidderModel>>(emptyList())
    val bidders: StateFlow<List<BidderModel>> = _bidders.asStateFlow()

    private val _bidEvents = MutableStateFlow<List<BidEventModel>>(emptyList())
    val bidEvents: StateFlow<List<BidEventModel>> = _bidEvents.asStateFlow()

    private val _isConnected = MutableStateFlow(Hosteday.realtime?.isConnected == true)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private var presenceChannel: PresenceChannel? = null
    private var currentSubscribedRoom: String? = null
    private var subscriptionJob: Job? = null
    private var membersCollectJob: Job? = null
    private var countdownJob: Job? = null

    init {
        observeConnectionState()
        loadAllAuctions()
    }

    private fun observeConnectionState() {
        val realtimeClient = Hosteday.realtime as? HostedayRealtimeClient ?: return
        _isConnected.value = realtimeClient.isConnected
        viewModelScope.launch {
            realtimeClient.connectionState.collect { state ->
                _isConnected.value = (state == RealtimeConnectionState.CONNECTED)
            }
        }
    }

    fun loadAllAuctions() {
        viewModelScope.launch {
            try {
                val allAuctions = fetchAllAuctions()
                _auctions.value = allAuctions
                val initial = _activeAuction.value?.let { current ->
                    allAuctions.firstOrNull { it.id == current.id }
                } ?: allAuctions.firstOrNull()

                if (initial != null) {
                    selectAuction(initial)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load auctions: ${e.message}", e)
            }
        }
    }

    fun selectAuction(auction: AuctionModel) {
        if (!isValidAuctionId(auction)) return

        val previousId = _activeAuction.value?.id
        val newRoomName = roomNameFor(auction.id)

        // 1. Cancel previous room collectors and unsubscribe from previous presence channel immediately
        subscriptionJob?.cancel()
        membersCollectJob?.cancel()
        membersCollectJob = null

        val realtimeClient = Hosteday.realtime as? HostedayRealtimeClient
        val oldPresenceChannel = currentSubscribedRoom?.let { "presence-$it" }
            ?: previousId?.let { "presence-${roomNameFor(it)}" }
        if (oldPresenceChannel != null && oldPresenceChannel != "presence-$newRoomName") {
            realtimeClient?.unsubscribe(oldPresenceChannel)
            presenceChannel = null
            currentSubscribedRoom = null
        }

        // 2. Reset local UI state for the newly selected auction
        _activeAuction.value = auction
        _currentHighBid.value = maxOf(auction.currentPrice, auction.startingPrice)
        _bidEvents.value = emptyList()
        _bidders.value = emptyList()
        startCountdownDisplay(auction)

        // 3. Subscribe to new presence channel and fetch bids for this auction
        subscriptionJob = viewModelScope.launch {
            subscribeToAuctionChannel(auctionId = auction.id, newRoomName = newRoomName)
            fetchBidsForAuction(auction)
        }
    }

    private suspend fun subscribeToAuctionChannel(
        auctionId: String,
        newRoomName: String
    ) {
        try {
            val realtimeClient = Hosteday.realtime as? HostedayRealtimeClient ?: return
            realtimeClient.connect()

            // Subscribe to presence-auction.{id}
            val channel = realtimeClient.subscribePresence(newRoomName)
            presenceChannel = channel
            currentSubscribedRoom = newRoomName

            // Bind unified per-auction event "auction.{id}" plus AuctionBidPlaced & client-new-bid
            channel.unbind(newRoomName)
            channel.unbind(EVENT_AUCTION_BID_PLACED)
            channel.unbind(EVENT_CLIENT_NEW_BID)

            channel.bind(newRoomName) { eventJson ->
                handleIncomingBid(eventJson, expectedAuctionId = auctionId)
            }
            channel.bind(EVENT_AUCTION_BID_PLACED) { eventJson ->
                handleIncomingBid(eventJson, expectedAuctionId = auctionId)
            }
            channel.bind(EVENT_CLIENT_NEW_BID) { eventJson ->
                handleIncomingBid(eventJson, expectedAuctionId = auctionId)
            }

            // Hydrate immediately if already subscribed with members
            if (channel.members.value.isNotEmpty()) {
                _bidders.value = channel.members.value.map { parseBidder(it) }
            }

            membersCollectJob = viewModelScope.launch {
                channel.members.collect { memberList ->
                    _bidders.value = memberList.map { memberJson -> parseBidder(memberJson) }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to subscribe to $newRoomName: ${e.message}", e)
        }
    }

    private suspend fun fetchAllAuctions(): List<AuctionModel> {
        val response = Hosteday.http.get(
            endpoint = "/api/auctions",
            withAuth = true
        )
        return extractRows(response)
            .map { AuctionModel.fromJsonObject(it, ::parseIsoTimestampToMillis) }
            .filter { isValidAuctionId(it) }
            .sortedWith(compareBy<AuctionModel> { it.numericId ?: Long.MAX_VALUE }.thenBy { it.id })
    }

    private fun startCountdownDisplay(auction: AuctionModel) {
        countdownJob?.cancel()
        val endsAtMillis = auction.endsAtMillis
        if (endsAtMillis == null) {
            _remainingSeconds.value = 0L
            return
        }

        countdownJob = viewModelScope.launch {
            while (isActive) {
                val remainingMs = endsAtMillis - System.currentTimeMillis()
                if (remainingMs <= 0L) {
                    _remainingSeconds.value = 0L
                    break
                } else {
                    _remainingSeconds.value = (remainingMs + 999L) / 1000L
                }
                delay(1000L)
            }
        }
    }

    private suspend fun fetchBidsForAuction(auction: AuctionModel) {
        try {
            val response = Hosteday.http.get(
                endpoint = "/api/auction_bids?sort=-id",
                withAuth = true,
                filters = listOf(
                    HostedayFilter("auction_id", auction.id)
                )
            )
            // Guard against stale response if user already switched auctions
            if (_activeAuction.value?.id != auction.id) return

            val rows = extractRows(response)
            val parsedBids = rows.mapNotNull { row ->
                val amount = row["amount"].asDoubleOrNull() ?: return@mapNotNull null
                val id = row["id"].asStringOrNull()?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
                val bidderId = row["bidder_id"].asStringOrNull() ?: ""
                val bidderName = row["bidder_name"].asStringOrNull()?.takeIf { it.isNotBlank() } ?: "Anonymous"
                val increment = row["increment"].asDoubleOrNull() ?: 0.0
                val platform = row["platform"].asStringOrNull()?.takeIf { it.isNotBlank() } ?: "unknown"
                val timestamp = row["timestamp"].asStringOrNull()?.takeIf { it.isNotBlank() }
                    ?: row["created_at"].asStringOrNull()?.takeIf { it.isNotBlank() }
                    ?: formatIsoUtc(System.currentTimeMillis())

                BidEventModel(
                    id = id,
                    bidderId = bidderId,
                    bidderName = bidderName,
                    amount = amount,
                    increment = increment,
                    platform = platform,
                    timestamp = timestamp
                )
            }.sortedWith(
                compareByDescending<BidEventModel> { it.amount }
                    .thenByDescending { it.numericId ?: Long.MIN_VALUE }
            )

            _bidEvents.value = parsedBids.take(20)

            val topBid = parsedBids.firstOrNull()
            val maxAmount = parsedBids.maxOfOrNull { it.amount } ?: 0.0
            val effectivePrice = maxOf(
                auction.currentPrice,
                auction.startingPrice,
                maxAmount
            )
            _currentHighBid.value = effectivePrice

            val updatedAuction = auction.copy(
                currentPrice = effectivePrice,
                winnerId = topBid?.bidderId?.takeIf { it.isNotBlank() } ?: auction.winnerId,
                winnerName = topBid?.bidderName?.takeIf { it.isNotBlank() } ?: auction.winnerName
            )
            _activeAuction.value = updatedAuction
            updateAuctionInList(updatedAuction)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to fetch auction_bids for auction #${auction.id}: ${e.message}", e)
        }
    }

    private suspend fun updateAuctionRecord(auctionId: String, body: JsonObject): JsonObject {
        val cleanId = auctionId.trim()
        val numeric = cleanId.toLongOrNull()
        require(cleanId.isNotBlank() && cleanId != "0" && (numeric == null || numeric > 0L)) {
            "Invalid auction ID for update: '$auctionId'"
        }
        require(body.isNotEmpty()) { "Update payload must contain at least one field." }

        return try {
            Hosteday.http.patch(
                endpoint = "/api/auctions/$cleanId",
                body = body,
                withAuth = true
            )
        } catch (e: HostedayException) {
            if (e.statusCode == 404 || e.statusCode == 405) {
                Hosteday.http.put(
                    endpoint = "/api/auctions/$cleanId",
                    body = body,
                    withAuth = true
                )
            } else {
                throw e
            }
        }
    }

    private fun updateAuctionInList(updated: AuctionModel) {
        _auctions.value = _auctions.value.map { item ->
            if (item.id == updated.id) updated else item
        }
    }

    private fun isValidAuctionId(auction: AuctionModel): Boolean {
        val id = auction.id.trim()
        if (id.isBlank() || id == "0") return false
        val num = id.toLongOrNull()
        return num == null || num > 0L
    }

    private fun parseBidder(memberJson: JsonObject): BidderModel {
        val id = memberJson["id"].asStringOrNull()
            ?: memberJson["user_id"].asStringOrNull()
            ?: "unknown"
        val info = memberJson["info"] as? JsonObject
        val name = info?.get("name").asStringOrNull()?.takeIf { it.isNotBlank() }
            ?: info?.get("display_name").asStringOrNull()?.takeIf { it.isNotBlank() }
            ?: info?.get("email").asStringOrNull()?.takeIf { it.isNotBlank() }
            ?: memberJson["name"].asStringOrNull()?.takeIf { it.isNotBlank() }
            ?: memberJson["email"].asStringOrNull()?.takeIf { it.isNotBlank() }
            ?: "User #$id"
        val avatarUrl = info?.get("avatar_url").asStringOrNull()
            ?: memberJson["avatar_url"].asStringOrNull()
        return BidderModel(id = id, name = name, avatarUrl = avatarUrl)
    }

    private fun handleIncomingBid(eventJson: JsonObject, expectedAuctionId: String) {
        val currentAuction = _activeAuction.value ?: return
        if (currentAuction.id != expectedAuctionId) return

        val data = unwrapPayload(eventJson)

        val eventAuctionId = data["auction_id"].asStringOrNull()
        if (!eventAuctionId.isNullOrBlank() && eventAuctionId != currentAuction.id) {
            return
        }

        val bidderId = data["bidder_id"].asStringOrNull() ?: ""
        val bidderName = data["bidder_name"].asStringOrNull()
            ?.takeIf { it.isNotBlank() } ?: "Anonymous"
        val amount = data["amount"].asDoubleOrNull() ?: return
        val increment = data["increment"].asDoubleOrNull() ?: 0.0
        val platform = data["platform"].asStringOrNull()
            ?.takeIf { it.isNotBlank() } ?: "unknown"
        val timestamp = data["timestamp"].asStringOrNull()
            ?.takeIf { it.isNotBlank() } ?: formatIsoUtc(System.currentTimeMillis())

        if (amount > _currentHighBid.value) {
            _currentHighBid.value = amount
            val updatedAuction = currentAuction.copy(
                currentPrice = amount,
                winnerId = bidderId.takeIf { it.isNotBlank() } ?: currentAuction.winnerId,
                winnerName = bidderName
            )
            _activeAuction.value = updatedAuction
            updateAuctionInList(updatedAuction)
        }

        val isDuplicate = _bidEvents.value.any { existing ->
            existing.bidderId == bidderId &&
                existing.amount == amount &&
                existing.platform.equals(platform, ignoreCase = true)
        }
        if (isDuplicate) return

        val newEvent = BidEventModel(
            id = UUID.randomUUID().toString(),
            bidderId = bidderId,
            bidderName = bidderName,
            amount = amount,
            increment = increment,
            platform = platform,
            timestamp = timestamp
        )
        _bidEvents.value = (listOf(newEvent) + _bidEvents.value)
            .sortedByDescending { it.amount }
            .take(20)
    }

    private fun unwrapPayload(eventJson: JsonObject): JsonObject {
        val payloadElement = eventJson["payload"]
        val unwrapped = when (payloadElement) {
            is JsonObject -> payloadElement
            is JsonPrimitive -> if (payloadElement.isString) {
                parseNestedJsonObject(payloadElement.content)
            } else null
            else -> null
        }
        if (unwrapped != null) return unwrapped

        if (eventJson["amount"] == null) {
            val dataElement = eventJson["data"]
            val unwrappedData = when (dataElement) {
                is JsonObject -> dataElement
                is JsonPrimitive -> if (dataElement.isString) {
                    parseNestedJsonObject(dataElement.content)
                } else null
                else -> null
            }
            if (unwrappedData != null) return unwrappedData
        }

        return eventJson
    }

    private fun parseNestedJsonObject(raw: String): JsonObject? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        return try {
            val parsed = lenientJson.parseToJsonElement(trimmed)
            when (parsed) {
                is JsonObject -> parsed
                is JsonPrimitive -> if (parsed.isString) {
                    lenientJson.parseToJsonElement(parsed.content.trim()) as? JsonObject
                } else null
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun placeBid(increment: Double, strings: AppStrings) {
        val user = Hosteday.auth.currentUser ?: return
        val bidderName = user.name.takeIf { it.isNotBlank() } ?: user.email

        executeSafely(strings, strings.bidPlacedSuccess) {
            val active = _activeAuction.value?.takeIf { isValidAuctionId(it) }
                ?: fetchAllAuctions().firstOrNull()?.also { selectAuction(it) }
                ?: throw IllegalStateException("No auction available.")
            require(isValidAuctionId(active)) { "Active auction has invalid ID: '${active.id}'" }

            val roomName = roomNameFor(active.id)
            val newAmount = _currentHighBid.value + increment
            val isoTimestamp = formatIsoUtc(System.currentTimeMillis())

            // 1. Optimistic UI update immediately
            _currentHighBid.value = newAmount
            val updatedAuction = active.copy(
                currentPrice = newAmount,
                winnerId = user.id,
                winnerName = bidderName
            )
            _activeAuction.value = updatedAuction
            updateAuctionInList(updatedAuction)

            val newEvent = BidEventModel(
                id = UUID.randomUUID().toString(),
                bidderId = user.id,
                bidderName = bidderName,
                amount = newAmount,
                increment = increment,
                platform = PLATFORM_ANDROID,
                timestamp = isoTimestamp
            )
            _bidEvents.value = (listOf(newEvent) + _bidEvents.value)
                .sortedByDescending { it.amount }
                .take(20)

            // 2. Insert bid into POST /api/auction_bids using buildJsonObject
            Hosteday.http.post(
                endpoint = "/api/auction_bids",
                body = buildJsonObject {
                    put("auction_id", active.id)
                    put("room_id", roomName)
                    put("bidder_id", user.id)
                    put("bidder_name", bidderName)
                    put("amount", newAmount)
                    put("increment", increment)
                    put("platform", PLATFORM_ANDROID)
                },
                withAuth = true
            )

            // 3. Broadcast immediately via official POST /api/realtime/events/presence (before PATCH)
            val bidPayload = buildJsonObject {
                put("auction_id", active.id)
                put("bidder_id", user.id)
                put("bidder_name", bidderName)
                put("amount", newAmount)
                put("increment", increment)
                put("platform", PLATFORM_ANDROID)
                put("timestamp", isoTimestamp)
            }
            runCatching {
                Hosteday.publishPresenceEvent(
                    channel = roomName,
                    event = EVENT_AUCTION_BID_PLACED,
                    payload = bidPayload
                )
            }.onFailure { err ->
                Log.e(TAG, "Failed to publish AuctionBidPlaced on $roomName: ${err.message}", err)
            }

            // 4. Update auction via PATCH /api/auctions/{id} inside isolated runCatching
            val auctionUpdateJson = buildJsonObject {
                put("current_price", newAmount)
                if (user.id.isNotBlank()) put("winner_id", user.id)
                if (bidderName.isNotBlank()) put("winner_name", bidderName)
            }
            runCatching {
                updateAuctionRecord(active.id, auctionUpdateJson)
            }.onFailure { err ->
                Log.e(TAG, "Failed to update auction #${active.id}: ${err.message}", err)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        subscriptionJob?.cancel()
        countdownJob?.cancel()
        membersCollectJob?.cancel()
        val room = currentSubscribedRoom
        if (room != null) {
            (Hosteday.realtime as? HostedayRealtimeClient)?.unsubscribe("presence-$room")
        }
    }

    private fun extractRows(response: JsonObject): List<JsonObject> {
        val dataElement = response["data"]
        return when (dataElement) {
            is JsonArray -> dataElement.mapNotNull { it as? JsonObject }
            is JsonObject -> {
                val nestedItems = dataElement["data"] as? JsonArray ?: dataElement["items"] as? JsonArray
                nestedItems?.mapNotNull { it as? JsonObject } ?: listOf(dataElement)
            }
            else -> {
                val items = response["items"] as? JsonArray
                items?.mapNotNull { it as? JsonObject } ?: emptyList()
            }
        }
    }

    private fun formatIsoUtc(epochMillis: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date(epochMillis))
    }

    private fun parseIsoTimestampToMillis(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        val normalized = raw.trim()
            .replace(Regex("\\.(\\d{3})\\d+"), ".$1")
            .replace(Regex("\\+00:00$"), "Z")
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSSX",
            "yyyy-MM-dd'T'HH:mm:ssX",
            "yyyy-MM-dd HH:mm:ss"
        )
        for (pattern in patterns) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val parsed = sdf.parse(normalized)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
            }
        }
        return null
    }

    private fun JsonElement?.asDoubleOrNull(): Double? {
        val primitive = this as? JsonPrimitive ?: return null
        return primitive.doubleOrNull ?: primitive.contentOrNull?.trim()?.toDoubleOrNull()
    }

    private fun JsonElement?.asStringOrNull(): String? {
        val primitive = this as? JsonPrimitive ?: return null
        return primitive.contentOrNull
    }

    companion object {
        private const val TAG = "LiveBiddingViewModel"
        private val lenientJson = Json { ignoreUnknownKeys = true; isLenient = true }
        const val EVENT_CLIENT_NEW_BID = "client-new-bid"
        const val EVENT_AUCTION_BID_PLACED = "AuctionBidPlaced"
        const val PLATFORM_ANDROID = "android"

        fun roomNameFor(auctionId: String): String = "auction.${auctionId.trim()}"
    }
}
