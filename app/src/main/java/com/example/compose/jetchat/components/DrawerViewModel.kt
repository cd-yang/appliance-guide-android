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

package com.example.compose.jetchat.components

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.compose.jetchat.data.ProfileMapper
import com.example.compose.jetchat.data.UserProfile
import com.example.compose.jetchat.data.UserProfileRepository
import com.example.compose.jetchat.profile.ProfileScreenState
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class DrawerViewModel : ViewModel() {

    private val repository = UserProfileRepository(FirebaseFirestore.getInstance())
    private val auth = FirebaseAuth.getInstance()

    private val _currentUserProfile = MutableLiveData<ProfileScreenState?>()
    val currentUserProfile: LiveData<ProfileScreenState?> = _currentUserProfile

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    init {
        loadCurrentUserProfile()
    }

    private fun loadCurrentUserProfile() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val currentUser = auth.currentUser
                if (currentUser != null) {
                    // Try to load from Firestore first
                    val userProfile = repository.getUserProfile(currentUser.uid)
                    if (userProfile != null) {
                        _currentUserProfile.value =
                                ProfileMapper.run { userProfile.toProfileScreenState() }
                    } else {
                        // Create a new profile if it doesn't exist
                        val newProfile =
                                UserProfile(
                                        id = currentUser.uid,
                                        username = currentUser.displayName ?: "User",
                                        avatarUrl = currentUser.photoUrl?.toString(),
                                        displayName = currentUser.displayName ?: "User"
                                )
                        repository.createUserProfile(currentUser.uid, newProfile)
                        _currentUserProfile.value =
                                ProfileMapper.run { newProfile.toProfileScreenState() }
                    }
                } else {
                    // No data found - set to null
                    _currentUserProfile.value = null
                }
            } catch (e: Exception) {
                // Handle error - set to null
                _currentUserProfile.value = null
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun refreshCurrentUserProfile() {
        loadCurrentUserProfile()
    }
}
