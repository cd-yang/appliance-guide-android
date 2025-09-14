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

package com.example.compose.jetchat.profile

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.compose.jetchat.data.ProfileMapper
import com.example.compose.jetchat.data.UserProfileRepository
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class ProfileViewModel : ViewModel() {

    private val repository = UserProfileRepository(FirebaseFirestore.getInstance())
    private var userId: String = ""

    fun setUserId(newUserId: String) {
        if (newUserId != userId) {
            userId = newUserId
            loadUserProfile()
        }
    }

    private fun loadUserProfile() {
        viewModelScope.launch {
            try {
                // Try to load from Firestore
                val userProfile = repository.getUserProfile(userId)
                if (userProfile != null) {
                    _userData.value = ProfileMapper.run { userProfile.toProfileScreenState() }
                } else {
                    // No data found - set to null
                    _userData.value = null
                }
            } catch (e: Exception) {
                // Handle error - set to null
                _userData.value = null
            }
        }
    }

    private val _userData = MutableLiveData<ProfileScreenState?>()
    val userData: LiveData<ProfileScreenState?> = _userData
}

@Immutable
data class ProfileScreenState(
        val userId: String,
        @DrawableRes val photo: Int?,
        val name: String,
        val displayName: String,
        val avatarUrl: String? = null, // Network image URL
        val bio: String? = null, // Personal bio
        val email: String? = null, // Email address
) {
    // fun isMe() = userId == meProfile.userId
}
