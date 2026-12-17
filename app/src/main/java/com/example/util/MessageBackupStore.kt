package com.example.util

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.data.entity.MessageEntity
import com.example.data.entity.UserEntity
import org.json.JSONArray
import org.json.JSONObject

/**
 * MessageBackupStore provides resilient on-device persistence for chat messages and chat partners.
 * This guarantees that even if a user logs out, switches accounts, or the local Room database cache
 * is refreshed, all previously sent and received messages remain saved and can be restored seamlessly.
 */
class MessageBackupStore(context: Context) {
    private val appContext: Context = context.applicationContext ?: context
    private val prefs: SharedPreferences by lazy {
        appContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }
    @Volatile
    private var cachedMessages: List<MessageEntity>? = null
    @Volatile
    private var cachedPartners: List<UserEntity>? = null

    companion object {
        private const val TAG = "MessageBackupStore"
        private const val PREF_NAME = "leno_message_backup_store"
        private const val KEY_MESSAGES = "backup_messages_v1"
        private const val KEY_PARTNERS = "backup_partners_v1"
        private const val MAX_MESSAGES = 1000
        internal fun statusRank(status: String, read: Boolean): Int {
            if (read || status.equals("READ", ignoreCase = true)) return 4
            return when (status.uppercase()) {
                "DELIVERED" -> 3
                "SENT" -> 2
                "SENDING" -> 1
                else -> 0
            }
        }

        internal fun mergeMonotonic(existing: MessageEntity?, incoming: MessageEntity): MessageEntity {
            val normIncomingRead = incoming.read || incoming.isRead || incoming.status.equals("READ", ignoreCase = true)
            val normIncomingStatus = if (normIncomingRead) "READ" else incoming.status.uppercase()
            val normalizedIncoming = incoming.copy(status = normIncomingStatus, read = normIncomingRead)
            if (existing == null) return normalizedIncoming

            val existingRead = existing.read || existing.isRead || existing.status.equals("READ", ignoreCase = true)
            val mergedRead = existingRead || normIncomingRead
            val existingRank = statusRank(existing.status, existingRead)
            val incomingRank = statusRank(normIncomingStatus, normIncomingRead)
            val finalStatus = when {
                mergedRead -> "READ"
                existingRank > incomingRank -> existing.status.uppercase()
                else -> normIncomingStatus
            }
            val useExistingEdit = (existing.editedAt ?: 0L) > (normalizedIncoming.editedAt ?: 0L)
            return normalizedIncoming.copy(
                text = if (useExistingEdit) existing.text else normalizedIncoming.text,
                editedAt = if (useExistingEdit) existing.editedAt else (normalizedIncoming.editedAt ?: existing.editedAt),
                reaction = normalizedIncoming.reaction ?: existing.reaction,
                replyToMessageId = normalizedIncoming.replyToMessageId ?: existing.replyToMessageId,
                replyToText = normalizedIncoming.replyToText ?: existing.replyToText,
                replyToSenderName = normalizedIncoming.replyToSenderName ?: existing.replyToSenderName,
                status = finalStatus,
                read = mergedRead
            )
        }
    }

    /**
     * Persists a message to the resilient backup store without ever downgrading READ status.
     */
    @Synchronized
    fun saveMessage(message: MessageEntity) {
        try {
            val list = getAllMessagesInternal().toMutableList()
            val existing = list.firstOrNull { it.messageId == message.messageId }
            val merged = mergeMonotonic(existing, message)
            list.removeAll { it.messageId == message.messageId }
            list.add(merged)

            // Keep within sensible storage bounds
            val trimmed = if (list.size > MAX_MESSAGES) {
                list.sortedByDescending { it.timestamp }.take(MAX_MESSAGES)
            } else {
                list
            }

            saveMessagesInternal(trimmed)
            Log.d(TAG, "Saved message ${message.messageId} to resilient store (total: ${trimmed.size})")
        } catch (e: Exception) {
            Log.w(TAG, "Failed to backup message ${message.messageId}: ${e.message}")
        }
    }

    /**
     * Persists multiple messages in a batch while preserving monotonic read/delivery state.
     */
    @Synchronized
    fun saveMessages(messages: List<MessageEntity>) {
        if (messages.isEmpty()) return
        try {
            val map = getAllMessagesInternal().associateBy { it.messageId }.toMutableMap()
            messages.forEach { msg ->
                map[msg.messageId] = mergeMonotonic(map[msg.messageId], msg)
            }
            val list = map.values.sortedByDescending { it.timestamp }.take(MAX_MESSAGES)
            saveMessagesInternal(list)
            Log.d(TAG, "Batch saved ${messages.size} messages to backup store")
        } catch (e: Exception) {
            Log.w(TAG, "Failed to batch backup messages: ${e.message}")
        }
    }

    /**
     * Marks backed up messages as read between user aliases and partner aliases.
     */
    @Synchronized
    fun markMessagesAsRead(userAliases: List<String>, partnerAliases: List<String>) {
        if (userAliases.isEmpty() || partnerAliases.isEmpty()) return
        try {
            val uSet = userAliases.toSet()
            val pSet = partnerAliases.toSet()
            val current = getAllMessagesInternal()
            var modified = false
            val updated = current.map { msg ->
                if (msg.receiverId in uSet && msg.senderId in pSet && (!msg.isRead || !msg.status.equals("READ", ignoreCase = true))) {
                    modified = true
                    msg.copy(status = "READ", read = true)
                } else {
                    msg
                }
            }
            if (modified) {
                saveMessagesInternal(updated)
                Log.d(TAG, "Marked messages as read in resilient backup store")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to mark messages as read in backup: ${e.message}")
        }
    }

    /**
     * Updates status and read flag of a specific message in backup store monotonically.
     */
    @Synchronized
    fun updateMessageStatus(messageId: String, status: String) {
        if (messageId.isBlank()) return
        try {
            val current = getAllMessagesInternal()
            var modified = false
            val isRead = status.equals("READ", ignoreCase = true)
            val normStatus = if (isRead) "READ" else status.uppercase()
            val updated = current.map { msg ->
                if (msg.messageId == messageId) {
                    val alreadyRead = msg.read || msg.isRead || msg.status.equals("READ", ignoreCase = true)
                    val newRead = alreadyRead || isRead
                    val finalStatus = if (newRead) "READ" else if (statusRank(normStatus, isRead) >= statusRank(msg.status, alreadyRead)) normStatus else msg.status.uppercase()
                    if (finalStatus != msg.status || newRead != msg.read) {
                        modified = true
                    }
                    msg.copy(status = finalStatus, read = newRead)
                } else {
                    msg
                }
            }
            if (modified) {
                saveMessagesInternal(updated)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to update message status in backup: ${e.message}")
        }
    }

    @Synchronized
    fun updateMessageReaction(messageId: String, reaction: String?) {
        if (messageId.isBlank()) return
        try {
            val current = getAllMessagesInternal()
            var modified = false
            val updated = current.map { msg ->
                if (msg.messageId == messageId) {
                    modified = true
                    msg.copy(reaction = reaction)
                } else msg
            }
            if (modified) saveMessagesInternal(updated)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to update reaction in backup: ${e.message}")
        }
    }

    @Synchronized
    fun editMessageText(messageId: String, newText: String, editedAt: Long) {
        if (messageId.isBlank()) return
        try {
            val current = getAllMessagesInternal()
            var modified = false
            val updated = current.map { msg ->
                if (msg.messageId == messageId) {
                    modified = true
                    msg.copy(text = newText, editedAt = editedAt)
                } else msg
            }
            if (modified) saveMessagesInternal(updated)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to edit message text in backup: ${e.message}")
        }
    }

    /**
     * Deletes a specific message from resilient backup store.
     */
    @Synchronized
    fun deleteMessage(messageId: String) {
        if (messageId.isBlank()) return
        try {
            val current = getAllMessagesInternal()
            val filtered = current.filter { it.messageId != messageId }
            if (filtered.size != current.size) {
                saveMessagesInternal(filtered)
                Log.d(TAG, "Deleted message $messageId from resilient backup store")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to delete message $messageId in backup: ${e.message}")
        }
    }

    /**
     * Deletes all backed-up messages between user aliases and partner aliases.
     */
    @Synchronized
    fun deleteConversationMessages(userAliases: Set<String>, partnerAliases: Set<String>) {
        if (userAliases.isEmpty() || partnerAliases.isEmpty()) return
        try {
            val current = getAllMessagesInternal()
            val filtered = current.filterNot { msg ->
                (msg.senderId in userAliases && msg.receiverId in partnerAliases) ||
                    (msg.senderId in partnerAliases && msg.receiverId in userAliases)
            }
            if (filtered.size != current.size) {
                saveMessagesInternal(filtered)
                Log.d(TAG, "Cleared ${current.size - filtered.size} backed-up conversation messages")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to clear conversation messages in backup: ${e.message}")
        }
    }

    /**
     * Retrieves all messages relevant to a user (as sender or receiver).
     */
    fun getMessagesForUser(userId: String, aliasIds: List<String> = emptyList()): List<MessageEntity> {
        if (userId.isBlank()) return emptyList()
        val ids = (listOf(userId) + aliasIds.filter { it.isNotBlank() }).toSet()
        val all = getAllMessagesInternal()
        return all.filter { it.senderId in ids || it.receiverId in ids }
            .sortedBy { it.timestamp }
    }

    /**
     * Migrates message sender/receiver IDs when account UID links change.
     */
    @Synchronized
    fun migrateUserId(oldUid: String, newUid: String) {
        if (oldUid.isBlank() || newUid.isBlank() || oldUid == newUid) return
        try {
            val list = getAllMessagesInternal().toMutableList()
            var changed = false
            val updated = list.map { msg ->
                var m = msg
                if (m.senderId == oldUid) {
                    m = m.copy(senderId = newUid)
                    changed = true
                }
                if (m.receiverId == oldUid) {
                    m = m.copy(receiverId = newUid)
                    changed = true
                }
                m
            }
            if (changed) {
                saveMessagesInternal(updated)
                Log.d(TAG, "Migrated messages from $oldUid to $newUid in backup store")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error migrating messages in backup store: ${e.message}")
        }
    }

    /**
     * Retrieves all backed-up messages across the device.
     */
    fun getAllMessages(): List<MessageEntity> = getAllMessagesInternal()

    /**
     * Saves a chat partner's profile so it is never lost if Room users are purged.
     * Note: Current user must never be saved as a chat partner profile.
     */
    @Synchronized
    fun saveChatPartnerProfile(partner: UserEntity) {
        if (partner.userId.isBlank() || partner.isCurrentUser) return
        try {
            val partnersJson = prefs.getString(KEY_PARTNERS, "[]") ?: "[]"
            val array = JSONArray(partnersJson)
            val updated = JSONArray()

            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val uid = obj.optString("userId", "").trim()
                val uname = obj.optString("username", "").trim()
                val lid = obj.optString("linoId", "").trim()
                val matchesUid = uid.isNotBlank() && partner.userId.isNotBlank() && uid == partner.userId
                val matchesUname = uname.isNotBlank() && partner.username.isNotBlank() && uname.equals(partner.username, ignoreCase = true)
                val matchesLid = lid.isNotBlank() && partner.linoId.isNotBlank() && lid.equals(partner.linoId, ignoreCase = true)
                if (!matchesUid && !matchesUname && !matchesLid) {
                    updated.put(obj)
                }
            }

            val pObj = JSONObject().apply {
                put("userId", partner.userId)
                put("username", partner.username)
                put("displayName", partner.displayName)
                put("bio", partner.bio)
                put("avatarUrl", partner.avatarUrl)
                put("isOnline", partner.isOnline)
                put("lastSeen", partner.lastSeen)
                put("statusMessage", partner.statusMessage)
                put("linoId", partner.linoId)
                put("isOfficial", partner.isOfficial)
                put("role", partner.role)
                put("assignedSubject", partner.assignedSubject)
            }
            updated.put(pObj)
            prefs.edit().putString(KEY_PARTNERS, updated.toString()).commit()
            cachedPartners = null
        } catch (e: Exception) {
            Log.w(TAG, "Failed to save partner profile: ${e.message}")
        }
    }

    @Synchronized
    fun removeChatPartnerProfile(userId: String) {
        if (userId.isBlank()) return
        try {
            val partnersJson = prefs.getString(KEY_PARTNERS, "[]") ?: "[]"
            val array = JSONArray(partnersJson)
            val updated = JSONArray()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                if (obj.optString("userId") != userId) {
                    updated.put(obj)
                }
            }
            prefs.edit().putString(KEY_PARTNERS, updated.toString()).commit()
            cachedPartners = null
        } catch (e: Exception) {
            Log.w(TAG, "Failed to remove partner profile: ${e.message}")
        }
    }

    fun purgeMockPartners() {
        try {
            val partnersJson = prefs.getString(KEY_PARTNERS, "[]") ?: "[]"
            val array = JSONArray(partnersJson)
            val updated = JSONArray()
            var modified = false
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val uid = obj.optString("userId", "").trim()
                val uname = obj.optString("username", "").trim().lowercase()
                val isMock = (uid.startsWith("user_len_") && uid.endsWith("_teacher")) ||
                    uid == "user_len_50638964" ||
                    uid == "test_dummy_user_to_purge" ||
                    uname in setOf("bello_maths", "ibrahim_quran", "fatima_english", "usman_skills")
                if (isMock && uid != "official_leno_account") {
                    modified = true
                    continue
                }
                updated.put(obj)
            }
            if (modified) {
                prefs.edit().putString(KEY_PARTNERS, updated.toString()).commit()
                cachedPartners = null
                Log.i(TAG, "Purged mock partners from MessageBackupStore.")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to purge mock partners: ${e.message}")
        }
    }

    /**
     * Retrieves all saved chat partner profiles.
     */
    fun getAllChatPartnerProfiles(): List<UserEntity> {
        val cached = cachedPartners
        if (cached != null) return cached

        val result = mutableListOf<UserEntity>()
        try {
            val partnersJson = prefs.getString(KEY_PARTNERS, "[]") ?: "[]"
            val array = JSONArray(partnersJson)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                result.add(
                    UserEntity(
                        userId = obj.optString("userId"),
                        username = obj.optString("username"),
                        displayName = obj.optString("displayName"),
                        bio = obj.optString("bio", "Connecting on Leno ✨"),
                        avatarUrl = obj.optString("avatarUrl"),
                        isOnline = obj.optBoolean("isOnline", false),
                        lastSeen = obj.optLong("lastSeen", 0L),
                        statusMessage = obj.optString("statusMessage", ""),
                        isCurrentUser = false,
                        linoId = obj.optString("linoId"),
                        isOfficial = obj.optBoolean("isOfficial", false),
                        role = obj.optString("role", "USER"),
                        assignedSubject = obj.optString("assignedSubject", "")
                    )
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to read saved partner profiles: ${e.message}")
        }
        cachedPartners = result
        return result
    }

    private fun getAllMessagesInternal(): List<MessageEntity> {
        val cached = cachedMessages
        if (cached != null) return cached

        val result = mutableListOf<MessageEntity>()
        try {
            val json = prefs.getString(KEY_MESSAGES, "[]") ?: "[]"
            val array = JSONArray(json)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                result.add(
                    MessageEntity(
                        messageId = obj.optString("messageId"),
                        senderId = obj.optString("senderId"),
                        receiverId = obj.optString("receiverId"),
                        text = obj.optString("text"),
                        imageUrl = if (obj.has("imageUrl") && !obj.isNull("imageUrl")) obj.getString("imageUrl") else null,
                        audioUrl = if (obj.has("audioUrl") && !obj.isNull("audioUrl")) obj.getString("audioUrl") else null,
                        audioDurationSeconds = obj.optInt("audioDurationSeconds", 0),
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                        status = obj.optString("status", "SENT"),
                        read = obj.optBoolean("read", obj.optString("status").equals("READ", ignoreCase = true)),
                        isSystemMessage = obj.optBoolean("isSystemMessage", false),
                        reaction = if (obj.has("reaction") && !obj.isNull("reaction")) obj.getString("reaction") else null,
                        replyToMessageId = if (obj.has("replyToMessageId") && !obj.isNull("replyToMessageId")) obj.getString("replyToMessageId") else null,
                        replyToText = if (obj.has("replyToText") && !obj.isNull("replyToText")) obj.getString("replyToText") else null,
                        replyToSenderName = if (obj.has("replyToSenderName") && !obj.isNull("replyToSenderName")) obj.getString("replyToSenderName") else null,
                        editedAt = if (obj.has("editedAt") && !obj.isNull("editedAt")) obj.getLong("editedAt") else null
                    )
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error parsing backup messages: ${e.message}")
        }
        cachedMessages = result
        return result
    }

    private fun saveMessagesInternal(messages: List<MessageEntity>) {
        val array = JSONArray()
        for (m in messages) {
            val obj = JSONObject().apply {
                put("messageId", m.messageId)
                put("senderId", m.senderId)
                put("receiverId", m.receiverId)
                put("text", m.text)
                put("imageUrl", m.imageUrl)
                put("audioUrl", m.audioUrl)
                put("audioDurationSeconds", m.audioDurationSeconds)
                put("timestamp", m.timestamp)
                put("status", m.status)
                put("read", m.read || m.isRead)
                put("isSystemMessage", m.isSystemMessage)
                put("reaction", m.reaction)
                put("replyToMessageId", m.replyToMessageId)
                put("replyToText", m.replyToText)
                put("replyToSenderName", m.replyToSenderName)
                put("editedAt", m.editedAt)
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_MESSAGES, array.toString()).commit()
        cachedMessages = messages
    }
}
