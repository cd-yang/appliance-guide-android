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

import com.example.compose.jetchat.profile.ProfileScreenState
import java.text.SimpleDateFormat
import java.util.Locale

/** Utility functions to map between UserProfile and ProfileScreenState */
object ProfileMapper {

    /** Convert UserProfile from Firestore to ProfileScreenState for UI */
    fun UserProfile.toProfileScreenState(): ProfileScreenState {
        return ProfileScreenState(
                userId = this.id,
                photo = null, // No longer use local resources, let UI handle avatar display
                name = this.username,
                displayName = this.displayName ?: this.username,
                avatarUrl = this.avatarUrl,
                bio = this.bio,
                email = this.email
        )
    }

    /** Convert ProfileScreenState to UserProfile for Firestore */
    fun ProfileScreenState.toUserProfile(): UserProfile {
        return UserProfile(
                id = this.userId,
                username = this.name,
                displayName = this.displayName,
                bio = this.bio,
                email = this.email
        )
    }

    /** Format timestamp to readable string */
    fun formatTimestamp(timestamp: com.google.firebase.Timestamp?): String {
        return timestamp?.let {
            val date = it.toDate()
            val formatter = SimpleDateFormat("MMM dd, yyyy 'at' HH:mm", Locale.getDefault())
            formatter.format(date)
        }
                ?: "Unknown"
    }
}
