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
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/** Utility class to initialize user profiles in Firestore */
object ProfileInitializer {

    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    /**
     * Initialize the current user's profile in Firestore This should be called after successful
     * authentication
     */
    suspend fun initializeCurrentUserProfile(): Boolean {
        val currentUser = auth.currentUser ?: return false

        return try {
            // Check if profile already exists
            val existingProfile =
                    firestore.collection("profiles").document(currentUser.uid).get().await()

            if (!existingProfile.exists()) {
                // Create new profile
                val newProfile =
                        UserProfile(
                                id = currentUser.uid,
                                username = currentUser.displayName ?: "User",
                                avatarUrl = currentUser.photoUrl?.toString(),
                                displayName = currentUser.displayName ?: "User",
                                bio = "",
                                email = currentUser.email,
                                createdAt = Timestamp.now(),
                                updatedAt = Timestamp.now()
                        )

                firestore.collection("profiles").document(currentUser.uid).set(newProfile).await()

                true
            } else {
                // Profile already exists, update it
                val existingData = UserProfile.fromDocument(existingProfile)
                if (existingData != null) {
                    val updatedProfile =
                            existingData.copy(
                                    username = currentUser.displayName ?: existingData.username,
                                    avatarUrl = currentUser.photoUrl?.toString()
                                                    ?: existingData.avatarUrl,
                                    displayName = currentUser.displayName
                                                    ?: existingData.displayName,
                                    email = currentUser.email ?: existingData.email,
                                    updatedAt = Timestamp.now()
                            )

                    firestore
                            .collection("profiles")
                            .document(currentUser.uid)
                            .set(updatedProfile)
                            .await()
                }
                true
            }
        } catch (e: Exception) {
            false
        }
    }

    /** Create a sample profile for testing */
    suspend fun createSampleProfile(
            uid: String,
            username: String,
            avatarUrl: String? = null
    ): Boolean {
        return try {
            val sampleProfile =
                    UserProfile(
                            id = uid,
                            username = username,
                            avatarUrl = avatarUrl,
                            displayName = username,
                            createdAt = Timestamp.now(),
                            updatedAt = Timestamp.now()
                    )

            firestore.collection("profiles").document(uid).set(sampleProfile).await()

            true
        } catch (e: Exception) {
            false
        }
    }

    /** Update user profile with new data */
    suspend fun updateUserProfile(
            uid: String,
            username: String? = null,
            avatarUrl: String? = null,
            displayName: String? = null,
            status: String? = null,
            position: String? = null,
            twitter: String? = null,
            bio: String? = null,
            email: String? = null
    ): Boolean {
        return try {
            val currentProfile = firestore.collection("profiles").document(uid).get().await()

            if (currentProfile.exists()) {
                val existingData = UserProfile.fromDocument(currentProfile)
                if (existingData != null) {
                    val updatedProfile =
                            existingData.copy(
                                    username = username ?: existingData.username,
                                    avatarUrl = avatarUrl ?: existingData.avatarUrl,
                                    displayName = displayName ?: existingData.displayName,
                                    bio = bio ?: existingData.bio,
                                    email = email ?: existingData.email,
                                    updatedAt = Timestamp.now()
                            )

                    firestore.collection("profiles").document(uid).set(updatedProfile).await()

                    true
                } else {
                    false
                }
            } else {
                false
            }
        } catch (e: Exception) {
            false
        }
    }
}
