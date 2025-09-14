/*
 * Copyright 2020 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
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

/** Data class representing a user profile from Firestore */
data class UserProfile(
        @PropertyName("id") val id: String = "",
        @PropertyName("username") val username: String = "",
        @PropertyName("avatar_url") val avatarUrl: String? = null,
        @PropertyName("created_at") val createdAt: Timestamp? = null,
        @PropertyName("updated_at") val updatedAt: Timestamp? = null,

        // Additional fields that might be useful
        @PropertyName("display_name") val displayName: String? = null,
        @PropertyName("bio") val bio: String? = null,
        @PropertyName("email") val email: String? = null
) {
    companion object {
        fun fromDocument(document: DocumentSnapshot): UserProfile? {
            return try {
                document.toObject(UserProfile::class.java)?.copy(id = document.id)
            } catch (e: Exception) {
                null
            }
        }
    }
}
