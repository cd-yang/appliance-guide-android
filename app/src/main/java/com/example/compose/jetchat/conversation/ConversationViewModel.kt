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

package com.example.compose.jetchat.conversation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.compose.jetchat.data.ConversationRepository
import com.example.compose.jetchat.services.ApiMessage
import com.example.compose.jetchat.services.FirebaseFunctionsService
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ConversationViewState(
        val messages: List<Message> = emptyList(),
        val isLoading: Boolean = false,
        val error: String? = null,
        val conversationId: String? = null
)

class ConversationViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {
    private val firebaseFunctionsService = FirebaseFunctionsService()
    private val dateFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
    private val conversationRepository =
            ConversationRepository(FirebaseFirestore.getInstance(), FirebaseAuth.getInstance())

    // Get conversation ID from navigation arguments
    private val conversationId: String? = savedStateHandle.get<String>("conversationId")

    private val _uiState = MutableStateFlow(ConversationViewState(conversationId = conversationId))
    val uiState = _uiState.asStateFlow()

    init {
        loadConversationMessages()
    }

    private fun loadConversationMessages() {
        val convId = conversationId ?: return

        viewModelScope.launch {
            conversationRepository.listenToMessages(convId).collect { messages ->
                // Convert Firestore messages to UI messages and reverse order for UI
                val uiMessages =
                        messages
                                .map { msg ->
                                    val author =
                                            when (msg.role) {
                                                "user" -> "user"
                                                "assistant" -> "AI Assistant"
                                                else -> "user"
                                            }
                                    Message(
                                            author = author,
                                            content = msg.content,
                                            timestamp = dateFormat.format(msg.timestamp.toDate())
                                    )
                                }
                                .reversed() // Reverse for UI display (newest first)

                _uiState.value = _uiState.value.copy(messages = uiMessages)
            }
        }
    }

    fun sendMessage(content: String) {
        if (content.isBlank()) return
        val convId = conversationId ?: return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)

            // Save message to Firestore
            val messageSent =
                    conversationRepository.sendMessage(
                            conversationId = convId,
                            content = content
                    )

            if (messageSent) {
                // Send to AI chatbot
                val apiMessages =
                        convertMessagesToApiFormat(
                                _uiState.value.messages +
                                        Message(
                                                author = "user",
                                                content = content,
                                                timestamp = getCurrentTime()
                                        )
                        )

                firebaseFunctionsService
                        .sendMessageToChatbot(apiMessages)
                        .fold(
                                onSuccess = { aiResponse ->
                                    // Save AI response to Firestore with AI
                                    // sender ID
                                    conversationRepository.sendMessage(
                                            conversationId = convId,
                                            content = aiResponse,
                                            role = "assistant"
                                    )
                                    _uiState.value = _uiState.value.copy(isLoading = false)
                                },
                                onFailure = { exception ->
                                    _uiState.value =
                                            _uiState.value.copy(
                                                    isLoading = false,
                                                    error =
                                                            "Failed to get AI response: ${exception.message}"
                                            )
                                }
                        )
            } else {
                _uiState.value =
                        _uiState.value.copy(isLoading = false, error = "Failed to send message")
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    /** Convert UI Message objects to API-compatible ApiMessage format */
    private fun convertMessagesToApiFormat(messages: List<Message>): List<ApiMessage> {
        return messages.reversed().map { message -> // Reverse back for API (oldest first)
            ApiMessage(
                    role =
                            when (message.author) {
                                "user" -> "user"
                                "AI Assistant" -> "assistant"
                                else -> "user"
                            },
                    content = message.content,
                    timestamp = Date(),
                    imageUrl = null
            )
        }
    }

    private fun getCurrentTime(): String {
        return dateFormat.format(Date())
    }
}
