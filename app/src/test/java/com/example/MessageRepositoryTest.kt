package com.example

import com.example.data.AppDatabase
import com.example.data.entity.MessageEntity
import com.example.data.model.Message
import com.example.data.repository.MessageRepository
import com.example.data.service.RemoteAccountService
import com.example.util.MessageBackupStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MessageRepositoryTest {

    @Test
    fun message_modelSerializationAndDeserialization() {
        val original = Message(
            id = "msg_123",
            chatId = "chat_abc",
            senderId = "user_1",
            senderName = "Alice",
            receiverId = "user_2",
            text = "Hello Firestore!",
            timestamp = 1700000000000L,
            read = true,
            status = "READ"
        )

        val map = original.toMap()
        assertEquals("msg_123", map["id"])
        assertEquals("chat_abc", map["chatId"])
        assertEquals("user_1", map["senderId"])
        assertEquals("Alice", map["senderName"])
        assertEquals("user_2", map["receiverId"])
        assertEquals("Hello Firestore!", map["text"])
        assertEquals(1700000000000L, map["timestamp"])
        assertEquals(true, map["read"])
        assertEquals("READ", map["status"])

        val reconstructed = Message.fromMap("msg_123", map)
        assertEquals(original.id, reconstructed.id)
        assertEquals(original.chatId, reconstructed.chatId)
        assertEquals(original.senderId, reconstructed.senderId)
        assertEquals(original.senderName, reconstructed.senderName)
        assertEquals(original.receiverId, reconstructed.receiverId)
        assertEquals(original.text, reconstructed.text)
        assertEquals(original.timestamp, reconstructed.timestamp)
        assertTrue(reconstructed.read)
        assertEquals("READ", reconstructed.status)
    }

    @Test
    fun messageRepository_sendAndRetrieveMessages() = runBlocking {
        val repo = MessageRepository(firestoreInstance = null) // Uses fallback

        val result = repo.sendMessage(
            text = "Real-time message test",
            senderId = "sender_101",
            senderName = "Bob",
            chatId = "room_1",
            receiverId = "user_202"
        )

        assertTrue(result.isSuccess)
        val sentMessage = result.getOrNull()
        assertNotNull(sentMessage)
        assertEquals("Real-time message test", sentMessage?.text)
        assertEquals("sender_101", sentMessage?.senderId)
        assertFalse(sentMessage?.read ?: true)

        val messages = repo.readMessagesOnce().getOrNull()
        assertNotNull(messages)
        assertEquals(1, messages?.size)
        assertEquals(sentMessage?.id, messages?.first()?.id)

        // Test stream flow
        val flowMessages = repo.getMessagesFlow().first()
        assertEquals(1, flowMessages.size)
        assertEquals("Real-time message test", flowMessages[0].text)

        // Mark as read
        repo.markMessageAsRead(sentMessage!!.id)
        val updatedMessages = repo.readMessagesOnce().getOrNull()
        assertTrue(updatedMessages?.first()?.read == true)
        assertEquals("READ", updatedMessages?.first()?.status)

        // Delete message
        repo.deleteMessage(sentMessage.id)
        val afterDelete = repo.readMessagesOnce().getOrNull()
        assertTrue(afterDelete?.isEmpty() == true)
    }

    @Test
    fun messageRepository_sendMessageWithImageUrl() = runBlocking {
        val repo = MessageRepository(firestoreInstance = null) // Fallback storage

        val result = repo.sendMessage(
            text = "Check out this photo!",
            senderId = "sender_101",
            senderName = "Bob",
            imageUrl = "https://firebasestorage.googleapis.com/v0/b/app.appspot.com/o/chat_images%2Fsample.jpg?alt=media"
        )

        assertTrue(result.isSuccess)
        val sentMessage = result.getOrNull()
        assertNotNull(sentMessage)
        assertEquals("Check out this photo!", sentMessage?.text)
        assertNotNull(sentMessage?.imageUrl)
        assertTrue(sentMessage?.imageUrl?.contains("firebasestorage.googleapis.com") == true)
    }

    @Test
    fun remoteMessageParser_extractsReactionQuotedReplyAndEditedAt() {
        val service = RemoteAccountService()
        val parsed = service.parseMessageFromData(
            docId = "msg_42",
            data = mapOf(
                "messageId" to "msg_42",
                "senderId" to "usr_a",
                "receiverId" to "usr_b",
                "text" to "Updated homework solution",
                "timestamp" to 1700000100000L,
                "status" to "SENT",
                "read" to true,
                "reaction" to "❤️",
                "replyToMessageId" to "msg_41",
                "replyToText" to "Check question 3",
                "replyToSenderName" to "Alice",
                "editedAt" to 1700000200000L
            )
        )

        assertNotNull(parsed)
        assertEquals("msg_42", parsed?.messageId)
        assertEquals("READ", parsed?.status)
        assertTrue(parsed?.isRead == true)
        assertEquals("❤️", parsed?.reaction)
        assertEquals("msg_41", parsed?.replyToMessageId)
        assertEquals("Check question 3", parsed?.replyToText)
        assertEquals("Alice", parsed?.replyToSenderName)
        assertEquals(1700000200000L, parsed?.editedAt)
    }

    @Test
    fun messageBackupStore_mergeMonotonicPreservesNewerEditsRepliesReactionsAndReadState() {
        val existing = MessageEntity(
            messageId = "msg_99",
            senderId = "usr_1",
            receiverId = "usr_2",
            text = "Edited text v2",
            timestamp = 1700000000000L,
            status = "READ",
            read = true,
            reaction = "👍",
            replyToMessageId = "msg_98",
            replyToText = "Original prompt",
            replyToSenderName = "Bob",
            editedAt = 1700000500000L
        )
        val staleIncoming = MessageEntity(
            messageId = "msg_99",
            senderId = "usr_1",
            receiverId = "usr_2",
            text = "Stale unedited text",
            timestamp = 1700000000000L,
            status = "SENT",
            read = false,
            reaction = null,
            replyToMessageId = null,
            editedAt = 1700000100000L
        )

        val merged = MessageBackupStore.mergeMonotonic(existing, staleIncoming)
        assertEquals("Edited text v2", merged.text)
        assertEquals(1700000500000L, merged.editedAt)
        assertEquals("READ", merged.status)
        assertTrue(merged.read)
        assertEquals("👍", merged.reaction)
        assertEquals("msg_98", merged.replyToMessageId)
        assertEquals("Original prompt", merged.replyToText)
        assertEquals("Bob", merged.replyToSenderName)

        // Newer edit overwrites older edit
        val newerIncoming = existing.copy(
            text = "Edited text v3",
            editedAt = 1700000900000L,
            reaction = "🔥"
        )
        val mergedNewer = MessageBackupStore.mergeMonotonic(existing, newerIncoming)
        assertEquals("Edited text v3", mergedNewer.text)
        assertEquals(1700000900000L, mergedNewer.editedAt)
        assertEquals("🔥", mergedNewer.reaction)
    }

    @Test
    fun appDatabase_migration19To20IsRegistered() {
        assertEquals(19, AppDatabase.MIGRATION_19_20.startVersion)
        assertEquals(20, AppDatabase.MIGRATION_19_20.endVersion)
    }
}
