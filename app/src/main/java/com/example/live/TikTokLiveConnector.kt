package com.example.live

import com.example.model.GiftType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

sealed class LiveConnectionState {
    data object Disconnected : LiveConnectionState()
    data class Connecting(val target: String) : LiveConnectionState()
    data class Connected(val target: String, val roomId: String, val modeLabel: String) : LiveConnectionState()
    data class Offline(val reasonMm: String) : LiveConnectionState()
    data class Error(val reasonMm: String) : LiveConnectionState()
}

sealed class TikTokLiveEvent {
    data class ViewerCountUpdated(val count: Int) : TikTokLiveEvent()
    data class ChatReceived(val sender: String, val comment: String) : TikTokLiveEvent()
    data class LikeReceived(val sender: String, val count: Int, val totalLikes: Long?) : TikTokLiveEvent()
    data class GiftReceived(
        val sender: String,
        val giftName: String,
        val diamondCost: Int,
        val repeatCount: Int,
        val mappedGift: GiftType,
    ) : TikTokLiveEvent()
    data class MemberJoined(val sender: String) : TikTokLiveEvent()
}

class TikTokLiveConnector(
    private val scope: CoroutineScope,
) {
    private val cookieStore = ConcurrentHashMap<String, List<Cookie>>()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .cookieJar(
            object : CookieJar {
                override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
                    val existing = cookieStore[url.host].orEmpty().associateBy { it.name }.toMutableMap()
                    cookies.forEach { existing[it.name] = it }
                    cookieStore[url.host] = existing.values.toList()
                }

                override fun loadForRequest(url: HttpUrl): List<Cookie> {
                    val host = url.host
                    val matched = mutableListOf<Cookie>()
                    cookieStore.forEach { (k, list) ->
                        if (host == k || host.endsWith(".$k") || k.endsWith(".$host")) {
                            matched += list
                        }
                    }
                    return matched
                }
            },
        )
        .build()

    private val _connectionState = MutableStateFlow<LiveConnectionState>(LiveConnectionState.Disconnected)
    val connectionState: StateFlow<LiveConnectionState> = _connectionState.asStateFlow()

    private val _events = MutableSharedFlow<TikTokLiveEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<TikTokLiveEvent> = _events.asSharedFlow()

    private var connectionJob: Job? = null
    private var activeWebSocket: WebSocket? = null

    fun disconnect() {
        connectionJob?.cancel()
        connectionJob = null
        activeWebSocket?.close(1000, "Disconnected")
        activeWebSocket = null
        _connectionState.value = LiveConnectionState.Disconnected
    }

    fun connect(username: String, bridgeWsUrl: String = "") {
        disconnect()
        val cleanUser = username.trim().removePrefix("@")
        val cleanWs = bridgeWsUrl.trim()

        if (cleanWs.startsWith("ws://") || cleanWs.startsWith("wss://")) {
            connectViaWebSocketBridge(cleanWs, cleanUser)
            return
        }

        if (cleanUser.isBlank()) {
            _connectionState.value = LiveConnectionState.Error("TikTok Username ထည့်သွင်းပါ")
            return
        }

        connectionJob = scope.launch(Dispatchers.IO) {
            runDirectTikTokConnection(cleanUser)
        }
    }

    private fun connectViaWebSocketBridge(wsUrl: String, label: String) {
        _connectionState.value = LiveConnectionState.Connecting(wsUrl)
        val req = Request.Builder().url(wsUrl).build()
        activeWebSocket = client.newWebSocket(
            req,
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    _connectionState.value = LiveConnectionState.Connected(
                        target = if (label.isNotBlank()) "@$label" else wsUrl,
                        roomId = "WS-Bridge",
                        modeLabel = "TikFinity / Bridge",
                    )
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    parseBridgeJsonMessage(text)
                }

                override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                    decodeWebcastResponse(bytes.toByteArray())
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    _connectionState.value = LiveConnectionState.Error(
                        "Bridge ချိတ်ဆက်မရပါ (${t.localizedMessage ?: "Connection failed"})",
                    )
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    if (_connectionState.value is LiveConnectionState.Connected) {
                        _connectionState.value = LiveConnectionState.Disconnected
                    }
                }
            },
        )
    }

    private suspend fun runDirectTikTokConnection(username: String) {
        _connectionState.value = LiveConnectionState.Connecting("@$username")
        val userAgent =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

        while (scope.isActive) {
            try {
                // 1. Fetch TikTok live page to obtain ttwid cookies & roomId
                val livePageReq = Request.Builder()
                    .url("https://www.tiktok.com/@$username/live")
                    .header("User-Agent", userAgent)
                    .header("Accept-Language", "en-US,en;q=0.9")
                    .build()

                val htmlBody = client.newCall(livePageReq).execute().use { resp ->
                    resp.body?.string().orEmpty()
                }

                // 2. Also query api-live/user/room for clean room status + viewer count
                val roomApiReq = Request.Builder()
                    .url("https://www.tiktok.com/api-live/user/room/?aid=1988&uniqueId=$username&sourceType=54")
                    .header("User-Agent", userAgent)
                    .header("Referer", "https://www.tiktok.com/@$username/live")
                    .build()

                val roomJsonStr = client.newCall(roomApiReq).execute().use { resp ->
                    resp.body?.string().orEmpty()
                }

                var roomId = ""
                var liveStatus = 0
                var initialViewers = 0

                if (roomJsonStr.startsWith("{")) {
                    val root = JSONObject(roomJsonStr)
                    val data = root.optJSONObject("data")
                    val userObj = data?.optJSONObject("user")
                    val liveRoom = data?.optJSONObject("liveRoom")
                    roomId = userObj?.optString("roomId").orEmpty()
                        .ifBlank { liveRoom?.optString("id").orEmpty() }
                    liveStatus = liveRoom?.optInt("status", 0)
                        ?: userObj?.optInt("status", 0) ?: 0
                    initialViewers = liveRoom?.optJSONObject("liveRoomStats")?.optInt("userCount", 0)
                        ?: liveRoom?.optInt("userCount", 0) ?: 0
                }

                if (roomId.isBlank()) {
                    val roomRegex = Regex(""""roomId"\s*:\s*"(\d+)"""")
                    roomId = roomRegex.find(htmlBody)?.groupValues?.getOrNull(1).orEmpty()
                }

                if (roomId.isBlank() || liveStatus == 4) {
                    _connectionState.value = LiveConnectionState.Offline(
                        "@$username သည် လက်ရှိ TikTok တွင် Live မဖွင့်ရသေးပါ",
                    )
                    delay(8000L)
                    continue
                }

                _connectionState.value = LiveConnectionState.Connected(
                    target = "@$username",
                    roomId = roomId,
                    modeLabel = "TikTok Direct",
                )
                if (initialViewers > 0) {
                    _events.tryEmit(TikTokLiveEvent.ViewerCountUpdated(initialViewers))
                }

                // 3. Poll Webcast IM endpoint using extracted cookies & roomId
                var cursor = ""
                var internalExt = ""
                var consecutiveEmpty = 0

                while (scope.isActive) {
                    val imUrl = buildString {
                        append("https://webcast.tiktok.com/webcast/im/fetch/")
                        append("?aid=1988&app_name=tiktok_web&device_platform=web_pc")
                        append("&room_id=").append(roomId)
                        if (cursor.isNotBlank()) append("&cursor=").append(cursor)
                        if (internalExt.isNotBlank()) append("&internal_ext=").append(internalExt)
                    }

                    val imReq = Request.Builder()
                        .url(imUrl)
                        .header("User-Agent", userAgent)
                        .header("Referer", "https://www.tiktok.com/")
                        .build()

                    val bytes = client.newCall(imReq).execute().use { resp ->
                        if (!resp.isSuccessful) ByteArray(0) else resp.body?.bytes() ?: ByteArray(0)
                    }

                    if (bytes.isNotEmpty()) {
                        val meta = decodeWebcastResponse(bytes)
                        if (meta.cursor.isNotBlank()) cursor = meta.cursor
                        if (meta.internalExt.isNotBlank()) internalExt = meta.internalExt
                        if (meta.messageCount > 0) {
                            consecutiveEmpty = 0
                        } else {
                            consecutiveEmpty++
                        }
                        delay(meta.fetchIntervalMs.coerceIn(1200L, 4000L))
                    } else {
                        consecutiveEmpty++
                        // Refresh room viewer count from api-live as fallback
                        refreshRoomStats(username, userAgent)
                        delay(3000L)
                    }

                    if (consecutiveEmpty >= 10) {
                        // Re-check if room is still live
                        break
                    }
                }
            } catch (_: kotlinx.coroutines.CancellationException) {
                break
            } catch (t: Throwable) {
                _connectionState.value = LiveConnectionState.Error(
                    "ချိတ်ဆက်မှု ပြတ်တောက်သွားပါသည် (${t.localizedMessage ?: "Network error"})",
                )
                delay(5000L)
            }
        }
    }

    private fun refreshRoomStats(username: String, userAgent: String) {
        try {
            val req = Request.Builder()
                .url("https://www.tiktok.com/api-live/user/room/?aid=1988&uniqueId=$username&sourceType=54")
                .header("User-Agent", userAgent)
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (body.startsWith("{")) {
                    val liveRoom = JSONObject(body).optJSONObject("data")?.optJSONObject("liveRoom")
                    val viewers = liveRoom?.optJSONObject("liveRoomStats")?.optInt("userCount", -1)
                        ?: liveRoom?.optInt("userCount", -1) ?: -1
                    if (viewers >= 0) {
                        _events.tryEmit(TikTokLiveEvent.ViewerCountUpdated(viewers))
                    }
                }
            }
        } catch (_: Throwable) {
        }
    }

    private fun parseBridgeJsonMessage(text: String) {
        try {
            val json = JSONObject(text)
            val eventName = json.optString("event").lowercase()
            val data = json.optJSONObject("data") ?: json

            when (eventName) {
                "gift" -> {
                    val sender = data.optString("nickname")
                        .ifBlank { data.optString("uniqueId") }
                        .ifBlank { "TikTok Viewer" }
                    val giftName = data.optString("giftName").ifBlank { "Gift" }
                    val diamonds = data.optInt("diamondCount", 1).coerceAtLeast(1)
                    val repeat = data.optInt("repeatCount", 1).coerceAtLeast(1)
                    val repeatEnd = data.optBoolean("repeatEnd", true)
                    if (repeatEnd || data.optInt("giftType", 0) != 1) {
                        _events.tryEmit(
                            TikTokLiveEvent.GiftReceived(
                                sender = sender,
                                giftName = giftName,
                                diamondCost = diamonds,
                                repeatCount = repeat,
                                mappedGift = mapTikTokGift(giftName, diamonds),
                            ),
                        )
                    }
                }
                "chat" -> {
                    val sender = data.optString("nickname").ifBlank { data.optString("uniqueId") }
                    val comment = data.optString("comment")
                    if (comment.isNotBlank()) {
                        _events.tryEmit(TikTokLiveEvent.ChatReceived(sender.ifBlank { "Viewer" }, comment))
                    }
                }
                "like" -> {
                    val sender = data.optString("nickname").ifBlank { data.optString("uniqueId") }
                    val count = data.optInt("likeCount", 1).coerceAtLeast(1)
                    val total = if (data.has("totalLikeCount")) data.optLong("totalLikeCount") else null
                    _events.tryEmit(TikTokLiveEvent.LikeReceived(sender.ifBlank { "Viewer" }, count, total))
                }
                "roomuser", "room_user" -> {
                    val viewers = data.optInt("viewerCount", -1)
                    if (viewers >= 0) {
                        _events.tryEmit(TikTokLiveEvent.ViewerCountUpdated(viewers))
                    }
                }
                "member" -> {
                    val sender = data.optString("nickname").ifBlank { data.optString("uniqueId") }
                    if (sender.isNotBlank()) {
                        _events.tryEmit(TikTokLiveEvent.MemberJoined(sender))
                    }
                }
            }
        } catch (_: Throwable) {
        }
    }

    private data class ResponseMeta(
        val cursor: String = "",
        val internalExt: String = "",
        val fetchIntervalMs: Long = 2000L,
        val messageCount: Int = 0,
    )

    private fun decodeWebcastResponse(bytes: ByteArray): ResponseMeta {
        var cursor = ""
        var internalExt = ""
        var fetchInterval = 2000L
        var msgCount = 0

        try {
            val fields = ProtoWire.readFields(bytes)
            for (f in fields) {
                when (f.fieldNumber) {
                    1 -> if (f.wireType == 2) {
                        msgCount++
                        decodeWebcastMessage(f.bytesValue)
                    }
                    2 -> if (f.wireType == 2) cursor = f.stringValue()
                    3 -> if (f.wireType == 0) fetchInterval = f.varintValue.coerceAtLeast(1000L)
                    5 -> if (f.wireType == 2) internalExt = f.stringValue()
                }
            }
        } catch (_: Throwable) {
        }
        return ResponseMeta(cursor, internalExt, fetchInterval, msgCount)
    }

    private fun decodeWebcastMessage(bytes: ByteArray) {
        var method = ""
        var payload = ByteArray(0)
        for (f in ProtoWire.readFields(bytes)) {
            when (f.fieldNumber) {
                1 -> if (f.wireType == 2) method = f.stringValue()
                2 -> if (f.wireType == 2) payload = f.bytesValue
            }
        }
        if (payload.isEmpty()) return

        when (method) {
            "WebcastGiftMessage" -> {
                var sender = "TikTok Viewer"
                var giftName = "Rose"
                var diamonds = 1
                var repeatCount = 1
                var repeatEnd = 1

                for (f in ProtoWire.readFields(payload)) {
                    when (f.fieldNumber) {
                        5 -> if (f.wireType == 0) repeatCount = f.varintValue.toInt().coerceAtLeast(1)
                        7 -> if (f.wireType == 2) sender = extractUserNickname(f.bytesValue).ifBlank { sender }
                        9 -> if (f.wireType == 0) repeatEnd = f.varintValue.toInt()
                        15 -> if (f.wireType == 2) {
                            for (gf in ProtoWire.readFields(f.bytesValue)) {
                                if (gf.fieldNumber == 12 && gf.wireType == 0) diamonds = gf.varintValue.toInt().coerceAtLeast(1)
                                if (gf.fieldNumber == 16 && gf.wireType == 2) giftName = gf.stringValue().ifBlank { giftName }
                            }
                        }
                    }
                }
                if (repeatEnd == 1 || diamonds > 1) {
                    _events.tryEmit(
                        TikTokLiveEvent.GiftReceived(
                            sender = sender,
                            giftName = giftName,
                            diamondCost = diamonds,
                            repeatCount = repeatCount,
                            mappedGift = mapTikTokGift(giftName, diamonds),
                        ),
                    )
                }
            }
            "WebcastChatMessage" -> {
                var sender = "Viewer"
                var content = ""
                for (f in ProtoWire.readFields(payload)) {
                    when (f.fieldNumber) {
                        2 -> if (f.wireType == 2) sender = extractUserNickname(f.bytesValue).ifBlank { sender }
                        3 -> if (f.wireType == 2) content = f.stringValue()
                    }
                }
                if (content.isNotBlank()) {
                    _events.tryEmit(TikTokLiveEvent.ChatReceived(sender, content))
                }
            }
            "WebcastLikeMessage" -> {
                var count = 1
                var total: Long? = null
                var sender = "Viewer"
                for (f in ProtoWire.readFields(payload)) {
                    when (f.fieldNumber) {
                        2 -> if (f.wireType == 0) count = f.varintValue.toInt().coerceAtLeast(1)
                        3 -> if (f.wireType == 0) total = f.varintValue
                        5 -> if (f.wireType == 2) sender = extractUserNickname(f.bytesValue).ifBlank { sender }
                    }
                }
                _events.tryEmit(TikTokLiveEvent.LikeReceived(sender, count, total))
            }
            "WebcastRoomUserSeqMessage" -> {
                for (f in ProtoWire.readFields(payload)) {
                    if (f.fieldNumber == 3 && f.wireType == 0) {
                        _events.tryEmit(TikTokLiveEvent.ViewerCountUpdated(f.varintValue.toInt().coerceAtLeast(0)))
                        break
                    }
                }
            }
            "WebcastMemberMessage" -> {
                for (f in ProtoWire.readFields(payload)) {
                    if (f.fieldNumber == 2 && f.wireType == 2) {
                        val nick = extractUserNickname(f.bytesValue)
                        if (nick.isNotBlank()) _events.tryEmit(TikTokLiveEvent.MemberJoined(nick))
                        break
                    }
                }
            }
        }
    }

    private fun extractUserNickname(userBytes: ByteArray): String {
        var nickname = ""
        var uniqueId = ""
        for (f in ProtoWire.readFields(userBytes)) {
            when (f.fieldNumber) {
                3 -> if (f.wireType == 2) nickname = f.stringValue()
                38 -> if (f.wireType == 2) uniqueId = f.stringValue()
            }
        }
        return nickname.ifBlank { uniqueId }
    }

    companion object {
        fun mapTikTokGift(giftName: String, diamondCost: Int): GiftType {
            val lower = giftName.lowercase()
            return when {
                lower.contains("universe") || lower.contains("crown") || diamondCost >= 1000 -> GiftType.CROWN
                lower.contains("lion") || lower.contains("dragon") || lower.contains("galaxy") || diamondCost in 300..999 -> GiftType.LION
                lower.contains("doughnut") || lower.contains("perfume") || diamondCost in 26..299 -> GiftType.DOUGHNUT
                lower.contains("gg") || lower.contains("ice") || lower.contains("tiktok") || diamondCost in 10..25 -> GiftType.ICE_CREAM
                lower.contains("heart") || lower.contains("love") || diamondCost in 2..9 -> GiftType.HEART
                else -> GiftType.ROSE
            }
        }
    }
}

private object ProtoWire {
    data class WireField(
        val fieldNumber: Int,
        val wireType: Int,
        val varintValue: Long = 0L,
        val bytesValue: ByteArray = ByteArray(0),
    ) {
        fun stringValue(): String = bytesValue.toString(Charsets.UTF_8)
    }

    fun readFields(data: ByteArray): List<WireField> {
        val result = ArrayList<WireField>()
        val input = ByteArrayInputStream(data)
        while (input.available() > 0) {
            val tag = readVarint(input) ?: break
            val fieldNum = (tag ushr 3).toInt()
            val wireType = (tag and 0x7L).toInt()
            when (wireType) {
                0 -> {
                    val v = readVarint(input) ?: break
                    result += WireField(fieldNum, wireType, varintValue = v)
                }
                1 -> {
                    val buf = ByteArray(8)
                    if (input.read(buf) < 8) break
                    result += WireField(fieldNum, wireType, bytesValue = buf)
                }
                2 -> {
                    val len = (readVarint(input) ?: break).toInt()
                    if (len < 0 || len > input.available()) break
                    val buf = ByteArray(len)
                    if (len > 0 && input.read(buf) < len) break
                    result += WireField(fieldNum, wireType, bytesValue = buf)
                }
                5 -> {
                    val buf = ByteArray(4)
                    if (input.read(buf) < 4) break
                    result += WireField(fieldNum, wireType, bytesValue = buf)
                }
                else -> break
            }
        }
        return result
    }

    private fun readVarint(input: ByteArrayInputStream): Long? {
        var shift = 0
        var result = 0L
        while (shift < 64) {
            val b = input.read()
            if (b == -1) return null
            result = result or ((b.toLong() and 0x7FL) shl shift)
            if ((b and 0x80) == 0) return result
            shift += 7
        }
        return result
    }
}
