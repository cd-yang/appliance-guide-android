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

package com.example.compose.jetchat.services

import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.ktx.functions
import com.google.firebase.ktx.Firebase
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/** API-compatible Message structure matching the backend interface */
data class ApiMessage(
        val role: String, // "system" | "user" | "assistant"
        val content: String,
        val timestamp: Date,
        val imageUrl: String? = null
)

data class ChatResponse(val response: String, val timestamp: Long = System.currentTimeMillis())

class FirebaseFunctionsService {
    private val functions: FirebaseFunctions = Firebase.functions("us-east1")

    suspend fun sendMessageToChatbot(messages: List<ApiMessage>): Result<String> {
        return withContext(Dispatchers.IO) {
            try {
                val data =
                        hashMapOf(
                                "messages" to
                                        messages.map { message ->
                                            mapOf(
                                                    "role" to message.role,
                                                    "content" to message.content,
                                                    "timestamp" to
                                                            message.timestamp
                                                                    .time, // Convert Date to
                                                    // timestamp
                                                    "imageUrl" to message.imageUrl
                                            )
                                        }
                        )

                val result = functions.getHttpsCallable("applianceAssistant").call(data).await()
                functions
                        .getHttpsCallable("applianceAssistant")
                        .call(data)
                        .continueWith { task ->
                            val result = task.result.getData()
                            result
                        }
                        .addOnCompleteListener { task ->
                            if (task.isSuccessful) {
                                val result1 = task.result
                            } else {
                                val result1 = null
                            }
                        }

                val resultData = result.getData()
                val response =
                        if (resultData is Map<*, *>) {
                            @Suppress("UNCHECKED_CAST") resultData as Map<String, Any>
                        } else {
                            null
                        }
                val res = response?.get("response") as? Map<String, Any>
                val botMessage =
                        res?.get("content") as? String ?: "Sorry, I couldn't process your message."

                Result.success(botMessage)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }
}
