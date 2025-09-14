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
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.PropertyName

/** Data class representing a conversation in Firestore */
data class Conversation(
        @PropertyName("id") val id: String = "",
        @PropertyName("title") val title: String = "",
        @PropertyName("last_message") val lastMessage: String? = null,
        @PropertyName("last_message_timestamp") val lastMessageTimestamp: Timestamp? = null,
        @PropertyName("created_at") val createdAt: Timestamp = Timestamp.now(),
        @PropertyName("updated_at") val updatedAt: Timestamp = Timestamp.now()
) {
    companion object {
        fun fromDocument(document: DocumentSnapshot): Conversation? {
            return document.toObject(Conversation::class.java)?.copy(id = document.id)
        }
    }
}

/** Data class representing a message in a conversation */
data class ConversationMessage(
        @PropertyName("conversation_id") val conversationId: String = "",
        @PropertyName("role") val role: String = "",
        @PropertyName("content") val content: String = "",
        @PropertyName("timestamp") val timestamp: Timestamp = Timestamp.now()
) {
    companion object {
        fun fromDocument(document: DocumentSnapshot): ConversationMessage? {
            return document.toObject(ConversationMessage::class.java)
        }
    }
}
