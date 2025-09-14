/*
 * Copyright 2020 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.example.compose.jetchat.data

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

@Singleton
class ConversationRepository
@Inject
constructor(private val firestore: FirebaseFirestore, private val auth: FirebaseAuth) {

    private fun getUserConversationsCollection(userId: String) =
        firestore.collection("profiles").document(userId).collection("conversations")

    private fun getUserMessagesCollection(userId: String, conversationId: String) =
        getUserConversationsCollection(userId).document(conversationId).collection("messages")

    /** Get all conversations for the current user */
    suspend fun getUserConversations(): List<Conversation> {
        val currentUserId = auth.currentUser?.uid ?: return emptyList()

        return try {
            val snapshot =
                    getUserConversationsCollection(currentUserId)
                            .orderBy("last_message_timestamp", Query.Direction.DESCENDING)
                            .get()
                            .await()

            snapshot.documents.mapNotNull { Conversation.fromDocument(it) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** Listen to real-time updates for user conversations */
    fun listenToUserConversations(): Flow<List<Conversation>> = callbackFlow {
        val currentUserId =
                auth.currentUser?.uid
                        ?: run {
                            trySend(emptyList())
                            close()
                            return@callbackFlow
                        }

        val listener =
                getUserConversationsCollection(currentUserId)
                        .orderBy("last_message_timestamp", Query.Direction.DESCENDING)
                        .addSnapshotListener { snapshot, error ->
                            if (error != null) {
                                trySend(emptyList())
                                return@addSnapshotListener
                            }

                            val conversations =
                                    snapshot?.documents?.mapNotNull {
                                        Conversation.fromDocument(it)
                                    }
                                            ?: emptyList()

                            trySend(conversations)
                        }

        awaitClose { listener.remove() }
    }

    /** Create a new conversation */
    suspend fun createConversation(title: String): String? {
        val currentUserId = auth.currentUser?.uid ?: return null

        val conversation =
                Conversation(
                        title = title,
                        createdAt = Timestamp.now(),
                        updatedAt = Timestamp.now()
                )

        return try {
            val documentRef = getUserConversationsCollection(currentUserId).add(conversation).await()
            documentRef.id
        } catch (e: Exception) {
            null
        }
    }

    /** Get a specific conversation by ID */
    suspend fun getConversation(conversationId: String): Conversation? {
        val currentUserId = auth.currentUser?.uid ?: return null

        return try {
            val document = getUserConversationsCollection(currentUserId).document(conversationId).get().await()
            Conversation.fromDocument(document)
        } catch (e: Exception) {
            null
        }
    }

    /** Update conversation (e.g., after sending a message) */
    suspend fun updateConversation(
            conversationId: String,
            lastMessage: String,
            timestamp: Timestamp = Timestamp.now()
    ): Boolean {
        val currentUserId = auth.currentUser?.uid ?: return false

        return try {
            getUserConversationsCollection(currentUserId)
                    .document(conversationId)
                    .update(
                            mapOf(
                                    "last_message" to lastMessage,
                                    "last_message_timestamp" to timestamp,
                                    "updated_at" to timestamp
                            )
                    )
                    .await()
            true
        } catch (e: Exception) {
            false
        }
    }

    /** Get messages for a conversation */
    suspend fun getMessages(conversationId: String, limit: Int = 50): List<ConversationMessage> {
        val currentUserId = auth.currentUser?.uid ?: return emptyList()

        return try {
            val snapshot =
                    getUserMessagesCollection(currentUserId, conversationId)
                            .orderBy("timestamp", Query.Direction.ASCENDING)
                            .limit(limit.toLong())
                            .get()
                            .await()

            snapshot.documents.mapNotNull { ConversationMessage.fromDocument(it) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** Listen to real-time messages in a conversation */
    fun listenToMessages(conversationId: String): Flow<List<ConversationMessage>> = callbackFlow {
        val currentUserId = auth.currentUser?.uid
                ?: run {
                    trySend(emptyList())
                    close()
                    return@callbackFlow
                }

        val listener =
                getUserMessagesCollection(currentUserId, conversationId)
                        .orderBy("timestamp", Query.Direction.ASCENDING)
                        .addSnapshotListener { snapshot, error ->
                            if (error != null) {
                                trySend(emptyList())
                                return@addSnapshotListener
                            }

                            val messages =
                                    snapshot?.documents?.mapNotNull {
                                        ConversationMessage.fromDocument(it)
                                    }
                                            ?: emptyList()

                            trySend(messages)
                        }

        awaitClose { listener.remove() }
    }

    /** Send a message to a conversation */
    suspend fun sendMessage(
            conversationId: String,
            content: String,
            role: String = "user"
    ): Boolean {
        val currentUserId = auth.currentUser?.uid ?: return false

        val message =
                ConversationMessage(
                        conversationId = conversationId,
                        role = role,
                        content = content,
                        timestamp = Timestamp.now()
                )

        return try {
            // Add message to user's messages subcollection
            getUserMessagesCollection(currentUserId, conversationId)
                    .add(message)
                    .await()

            // Update conversation's last message
            updateConversation(conversationId, content, message.timestamp)

            true
        } catch (e: Exception) {
            false
        }
    }

    /** Delete a conversation */
    suspend fun deleteConversation(conversationId: String): Boolean {
        val currentUserId = auth.currentUser?.uid ?: return false

        return try {
            getUserConversationsCollection(currentUserId).document(conversationId).delete().await()
            true
        } catch (e: Exception) {
            false
        }
    }
}
