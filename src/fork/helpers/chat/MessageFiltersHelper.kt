package desu.inugram.helpers.chat

import desu.inugram.InuConfig
import org.telegram.messenger.DialogObject
import org.telegram.messenger.MessageObject
import org.telegram.messenger.MessagesController
import org.telegram.tgnet.TLRPC
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * User-defined message filters: hide or spoiler messages matching
 * chat + sender + type parameters. Evaluated independently of (and OR-ed
 * with) the blocked-users rule and plugin verdicts in [BlockedMessagesHelper].
 *
 * Storage is one exportable [InuConfig] JSON string mapping account ids to
 * filter arrays, so filters are per-account but survive settings backup.
 * Chat/sender tokens are raw strings (numeric ids or @usernames) resolved
 * lazily at match time, so renamed peers keep working.
 */
object MessageFiltersHelper {
    const val ACTION_SPOILER = InuConfig.BlockedMessagesModeItem.SPOILER
    const val ACTION_HIDE = InuConfig.BlockedMessagesModeItem.HIDE

    const val TYPE_TEXT = "text"
    const val TYPE_PHOTO = "photo"
    const val TYPE_VIDEO = "video"
    const val TYPE_GIF = "gif"
    const val TYPE_VOICE = "voice"
    const val TYPE_ROUND = "round"
    const val TYPE_MUSIC = "music"
    const val TYPE_FILE = "file"
    const val TYPE_STICKER = "sticker"
    const val TYPE_POLL = "poll"
    const val TYPE_GEO = "geo"
    const val TYPE_FWD_ANY = "fwd_any"
    const val TYPE_FWD_CHANNEL = "fwd_channel"

    val MEDIA_TYPES = linkedSetOf(
        TYPE_TEXT, TYPE_PHOTO, TYPE_VIDEO, TYPE_GIF, TYPE_VOICE, TYPE_ROUND,
        TYPE_MUSIC, TYPE_FILE, TYPE_STICKER, TYPE_POLL, TYPE_GEO,
    )
    val FORWARD_TYPES = setOf(TYPE_FWD_ANY, TYPE_FWD_CHANNEL)
    val ALL_TYPES = MEDIA_TYPES + FORWARD_TYPES

    /** how far back the dialog preview falls back past hidden messages */
    const val PREVIEW_FALLBACK_SCAN = 10

    data class MessageFilter(
        val id: String = UUID.randomUUID().toString(),
        var name: String = "",
        var enabled: Boolean = true,
        var action: Int = ACTION_HIDE,
        val chats: MutableSet<String> = linkedSetOf(),
        val senders: MutableSet<String> = linkedSetOf(),
        val types: MutableSet<String> = linkedSetOf(),
    ) {
        fun toJson(): JSONObject = JSONObject().apply {
            put("id", id)
            put("name", name)
            put("enabled", enabled)
            put("action", action)
            put("chats", JSONArray(chats.toList()))
            put("senders", JSONArray(senders.toList()))
            put("types", JSONArray(types.toList()))
        }

        companion object {
            fun fromJson(obj: JSONObject): MessageFilter? = try {
                MessageFilter(
                    id = obj.optString("id").ifEmpty { return null },
                    name = obj.optString("name"),
                    enabled = obj.optBoolean("enabled", true),
                    action = obj.optInt("action", ACTION_HIDE).let {
                        if (it == ACTION_SPOILER) ACTION_SPOILER else ACTION_HIDE
                    },
                    chats = obj.optJSONArray("chats")?.toStringSet() ?: linkedSetOf(),
                    senders = obj.optJSONArray("senders")?.toStringSet() ?: linkedSetOf(),
                    types = obj.optJSONArray("types")?.toStringSet()
                        ?.filterTo(linkedSetOf()) { it in ALL_TYPES } ?: linkedSetOf(),
                )
            } catch (_: Exception) {
                null
            }

            private fun JSONArray.toStringSet(): MutableSet<String> =
                (0 until length()).mapTo(linkedSetOf()) { i -> optString(i) }
                    .filterTo(linkedSetOf()) { it.isNotBlank() }
        }
    }

    private val cacheLock = Any()
    private var cachedRaw: String? = null
    private val cachedFilters = HashMap<Int, List<MessageFilter>>()

    // filters are evaluated per message during list refresh, so the JSON is
    // parsed once per content change and then served from memory.
    private fun snapshot(): Map<Int, List<MessageFilter>> {
        synchronized(cacheLock) {
            val raw = InuConfig.MESSAGE_FILTERS.value
            if (raw != cachedRaw) {
                cachedRaw = raw
                cachedFilters.clear()
                try {
                    val root = JSONObject(raw)
                    for (key in root.keys()) {
                        val account = key.toIntOrNull() ?: continue
                        val arr = root.optJSONArray(key) ?: continue
                        cachedFilters[account] = (0 until arr.length()).mapNotNullTo(ArrayList()) {
                            arr.optJSONObject(it)?.let(MessageFilter::fromJson)
                        }
                    }
                } catch (_: Exception) {
                }
            }
            return HashMap(cachedFilters)
        }
    }

    fun getFilters(account: Int): MutableList<MessageFilter> =
        (snapshot()[account] ?: emptyList()).map {
            MessageFilter(
                id = it.id,
                name = it.name,
                enabled = it.enabled,
                action = it.action,
                chats = it.chats.toMutableSet(),
                senders = it.senders.toMutableSet(),
                types = it.types.toMutableSet(),
            )
        }.toMutableList()

    fun getFilter(account: Int, id: String): MessageFilter? =
        getFilters(account).firstOrNull { it.id == id }

    private fun saveFilters(account: Int, filters: List<MessageFilter>) {
        val root = try {
            JSONObject(InuConfig.MESSAGE_FILTERS.value.ifEmpty { "{}" })
        } catch (_: Exception) {
            JSONObject()
        }
        root.put(account.toString(), JSONArray(filters.map { it.toJson() }))
        val raw = root.toString()
        synchronized(cacheLock) {
            cachedRaw = raw
            cachedFilters[account] = ArrayList(filters)
        }
        InuConfig.MESSAGE_FILTERS.value = raw
        notifyChanged(account)
    }

    fun addFilter(account: Int, filter: MessageFilter) {
        val all = getFilters(account)
        all.add(filter)
        saveFilters(account, all)
    }

    fun updateFilter(account: Int, filter: MessageFilter) {
        val all = getFilters(account)
        val idx = all.indexOfFirst { it.id == filter.id }
        if (idx >= 0) all[idx] = filter else all.add(filter)
        saveFilters(account, all)
    }

    fun removeFilter(account: Int, id: String) {
        saveFilters(account, getFilters(account).filter { it.id != id })
    }

    fun notifyChanged(account: Int) {
        BlockedMessagesHelper.notifyChanged(account)
    }

    fun hasAny(): Boolean =
        snapshot().values.any { filters -> filters.any { it.enabled } }

    @JvmStatic
    fun hasAnyHide(): Boolean =
        snapshot().values.any { filters -> filters.any { it.enabled && it.action == ACTION_HIDE } }

    /** strongest matching enabled filter for this message, hide winning over spoiler */
    fun match(messageObject: MessageObject?): MessageFilter? {
        if (messageObject?.messageOwner == null || messageObject.storyItem != null) return null
        if (messageObject.messageOwner is TLRPC.TL_messageService) return null
        if (BlockedMessagesHelper.isRevealed(messageObject.currentAccount, messageObject.dialogId)) return null
        // snapshot lists are never mutated in place (saves replace them), so no copy here.
        val filters = snapshot()[messageObject.currentAccount] ?: return null
        var spoiler: MessageFilter? = null
        for (filter in filters) {
            if (!filter.enabled) continue
            if (!matches(messageObject, filter)) continue
            if (filter.action == ACTION_HIDE) return filter
            spoiler = spoiler ?: filter
        }
        return spoiler
    }

    @JvmStatic
    fun shouldHide(messageObject: MessageObject?): Boolean =
        match(messageObject)?.action == ACTION_HIDE

    @JvmStatic
    fun shouldSpoil(messageObject: MessageObject?): Boolean =
        match(messageObject) != null

    /**
     * dialog-list counterpart of [shouldHide]: when the dialog's preview message
     * matches an enabled HIDE filter, walks the already-cached per-dialog messages
     * (newest first, bounded) and returns the newest one that isn't hidden, so a
     * group row falls back to other users' messages. Spoiler matches pass through
     * untouched (their previews are spoilered downstream), and a null return means
     * a blank preview — never the hidden text.
     */
    @JvmStatic
    fun pickDialogPreview(
        account: Int,
        dialogId: Long,
        cached: ArrayList<MessageObject>?,
        current: MessageObject?,
    ): MessageObject? {
        if (current == null || !hasAnyHide()) return current
        if (match(current)?.action != ACTION_HIDE) return current
        if (cached == null) return null
        val cap = minOf(cached.size, PREVIEW_FALLBACK_SCAN)
        for (i in 0 until cap) {
            val msg = cached[i] ?: continue
            if (msg.dialogId != dialogId) continue
            if (msg.messageOwner == null || msg.messageOwner is TLRPC.TL_messageService) continue
            if (match(msg)?.action == ACTION_HIDE) continue
            return msg
        }
        return null
    }

    fun matches(messageObject: MessageObject, filter: MessageFilter): Boolean {
        if (filter.chats.isNotEmpty() && !matchesChat(messageObject, filter.chats)) return false
        if (filter.senders.isNotEmpty() && !matchesSender(messageObject, filter.senders)) return false
        if (!matchesTypes(messageObject, filter.types)) return false
        return true
    }

    private fun matchesChat(messageObject: MessageObject, chats: Set<String>): Boolean =
        chats.any { matchesPeer(messageObject.currentAccount, messageObject.dialogId, it) }

    private fun matchesSender(messageObject: MessageObject, senders: Set<String>): Boolean {
        val account = messageObject.currentAccount
        val candidates = arrayListOf(messageObject.fromChatId)
        messageObject.messageOwner.fwd_from?.from_id?.let { candidates.add(MessageObject.getPeerId(it)) }
        return senders.any { token -> candidates.any { matchesPeer(account, it, token) } }
    }

    private fun matchesPeer(account: Int, peerId: Long, token: String): Boolean {
        val norm = token.trim().removePrefix("@").lowercase()
        if (norm.isEmpty()) return false
        if (norm.matches(Regex("-?\\d+"))) return peerId.toString() == norm
        return peerUsername(account, peerId)?.lowercase() == norm
    }

    private fun peerUsername(account: Int, peerId: Long): String? {
        val controller = MessagesController.getInstance(account)
        val peer = if (peerId > 0) controller.getUser(peerId) else controller.getChat(-peerId)
        return peer?.let { DialogObject.getPublicUsername(it) }
    }

    fun peerName(account: Int, peerId: Long): String? {
        val controller = MessagesController.getInstance(account)
        val peer = if (peerId > 0) controller.getUser(peerId) else controller.getChat(-peerId)
        return peer?.let { DialogObject.getName(it) }
    }

    /** short human-readable summary of a token set for settings rows */
    fun describeTokens(account: Int, tokens: Set<String>): String? {
        if (tokens.isEmpty()) return null
        return tokens.take(3).joinToString(", ") { token ->
            val id = token.trim().removePrefix("@").toLongOrNull()
            if (id != null) peerName(account, id) ?: token else token
        }.let { if (tokens.size > 3) "$it…" else it }
    }

    fun matchesTypes(messageObject: MessageObject, types: Set<String>): Boolean {
        if (types.isEmpty()) return true
        val forwardReq = types.intersect(FORWARD_TYPES)
        if (forwardReq.isNotEmpty()) {
            val forwarded = messageObject.messageOwner.fwd_from != null
            val channel = isChannelForward(messageObject)
            if (!((TYPE_FWD_ANY in forwardReq && forwarded) || (TYPE_FWD_CHANNEL in forwardReq && channel))) return false
        }
        val mediaReq = types.intersect(MEDIA_TYPES)
        if (mediaReq.isNotEmpty() && messageMediaType(messageObject) !in mediaReq) return false
        return true
    }

    fun isChannelForward(messageObject: MessageObject): Boolean {
        val fwd = messageObject.messageOwner?.fwd_from ?: return false
        if (fwd.from_id is TLRPC.TL_peerChannel) return true
        return fwd.saved_from_peer is TLRPC.TL_peerChannel
    }

    fun messageMediaType(messageObject: MessageObject): String = when {
        messageObject.isGif || messageObject.isNewGif -> TYPE_GIF
        messageObject.isRoundVideo -> TYPE_ROUND
        messageObject.isVoice -> TYPE_VOICE
        messageObject.isSticker || messageObject.isAnimatedSticker -> TYPE_STICKER
        messageObject.isMusic -> TYPE_MUSIC
        messageObject.isVideo -> TYPE_VIDEO
        messageObject.isPhoto -> TYPE_PHOTO
        messageObject.isPoll -> TYPE_POLL
        messageObject.isLocation -> TYPE_GEO
        messageObject.isDocument -> TYPE_FILE
        else -> TYPE_TEXT
    }
}
