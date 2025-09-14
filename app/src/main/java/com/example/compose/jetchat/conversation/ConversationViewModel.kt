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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.compose.jetchat.services.ApiMessage
import com.example.compose.jetchat.services.FirebaseFunctionsService
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ConversationViewState(
        val messages: List<Message> = emptyList(),
        val isLoading: Boolean = false,
        val error: String? = null
)

class ConversationViewModel : ViewModel() {
    private val firebaseFunctionsService = FirebaseFunctionsService()
    private val dateFormat = SimpleDateFormat("h:mm a", Locale.getDefault())

    private val initialMessage =
            Message(
                    author = "AI Assistant",
                    content = "Hello! I'm your appliance assistant. How can I help you today?",
                    timestamp = getCurrentTime()
            )

    private val _uiState =
            MutableStateFlow(ConversationViewState(messages = listOf(initialMessage)))
    val uiState = _uiState.asStateFlow()

    fun sendMessage(content: String) {
        if (content.isBlank()) return

        // Add user message immediately
        val userMessage = Message(author = "user", content = content, timestamp = getCurrentTime())

        val currentMessages = _uiState.value.messages.toMutableList()
        currentMessages.add(0, userMessage)

        _uiState.value =
                _uiState.value.copy(messages = currentMessages, isLoading = true, error = null)

        // Send message to AI chatbot
        viewModelScope.launch {
            // Convert all messages to API format
            val apiMessages = convertMessagesToApiFormat(currentMessages)

            firebaseFunctionsService
                    .sendMessageToChatbot(apiMessages)
                    .fold(
                            onSuccess = { aiResponse ->
                                val aiMessage =
                                        Message(
                                                author = "AI Assistant",
                                                content = aiResponse,
                                                timestamp = getCurrentTime()
                                        )

                                val updatedMessages = _uiState.value.messages.toMutableList()
                                updatedMessages.add(0, aiMessage)

                                _uiState.value =
                                        _uiState.value.copy(
                                                messages = updatedMessages,
                                                isLoading = false
                                        )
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
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    /** Convert UI Message objects to API-compatible ApiMessage format */
    private fun convertMessagesToApiFormat(messages: List<Message>): List<ApiMessage> {
        // Reverse the list since UI messages are in reverse order (newest first)
        // but API expects chronological order (oldest first)
        val reversedMessages = messages.reversed()

        // Filter out the first AI Assistant message if it exists (usually the welcome message)
        val filteredMessages =
                if (reversedMessages.isNotEmpty() &&
                                reversedMessages.first().author == "AI Assistant"
                ) {
                    reversedMessages.drop(1) // Skip the first AI Assistant message
                } else {
                    reversedMessages
                }

        return filteredMessages.map { message ->
            ApiMessage(
                    role =
                            when (message.author) {
                                "me", "user" -> "user"
                                "AI Assistant" -> "assistant"
                                else -> "user" // Default to user for any other authors
                            },
                    content = message.content,
                    timestamp =
                            Date(), // Use current time since we can't parse the display timestamp
                    imageUrl = null // No image support for now
            )
        }
    }

    private fun getCurrentTime(): String {
        return dateFormat.format(Date())
    }
}
