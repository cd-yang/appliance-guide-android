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

import com.google.firebase.firestore.FirebaseFirestore
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.tasks.await

@Singleton
class UserProfileRepository @Inject constructor(private val firestore: FirebaseFirestore) {

    /** Get user profile by UID from Firestore */
    suspend fun getUserProfile(uid: String): UserProfile? {
        return try {
            val document = firestore.collection("profiles").document(uid).get().await()
            UserProfile.fromDocument(document)
        } catch (e: Exception) {
            null
        }
    }

    /** Get user profile as Flow for reactive updates */
    fun getUserProfileFlow(uid: String): Flow<UserProfile?> = flow {
        try {
            val document = firestore.collection("profiles").document(uid).get().await()
            emit(UserProfile.fromDocument(document))
        } catch (e: Exception) {
            emit(null)
        }
    }

    /** Listen to real-time updates for user profile */
    fun listenToUserProfile(uid: String): Flow<UserProfile?> = callbackFlow {
        val listener =
                firestore.collection("profiles").document(uid).addSnapshotListener { snapshot, error
                    ->
                    if (error != null) {
                        // Handle error
                        trySend(null)
                        return@addSnapshotListener
                    }

                    snapshot?.let { doc -> trySend(UserProfile.fromDocument(doc)) }
                }

        awaitClose { listener.remove() }
    }

    /** Update user profile in Firestore */
    suspend fun updateUserProfile(uid: String, profile: UserProfile): Boolean {
        return try {
            firestore.collection("profiles").document(uid).set(profile).await()
            true
        } catch (e: Exception) {
            false
        }
    }

    /** Create a new user profile in Firestore */
    suspend fun createUserProfile(uid: String, profile: UserProfile): Boolean {
        return try {
            firestore.collection("profiles").document(uid).set(profile).await()
            true
        } catch (e: Exception) {
            false
        }
    }
}
