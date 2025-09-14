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
import com.example.compose.jetchat.data.Conversation
import com.example.compose.jetchat.data.ConversationRepository
import com.example.compose.jetchat.data.ProfileMapper
import com.example.compose.jetchat.data.UserProfile
import com.example.compose.jetchat.data.UserProfileRepository
import com.example.compose.jetchat.profile.ProfileScreenState
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DrawerViewModel : ViewModel() {

    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val repository = UserProfileRepository(firestore)
    private val conversationRepository = ConversationRepository(firestore, auth)

    private val _currentUserProfile = MutableLiveData<ProfileScreenState?>()
    val currentUserProfile: LiveData<ProfileScreenState?> = _currentUserProfile

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    private val _conversations = MutableStateFlow<List<Conversation>>(emptyList())
    val conversations: StateFlow<List<Conversation>> = _conversations.asStateFlow()

    private val _isCreatingConversation = MutableStateFlow(false)
    val isCreatingConversation: StateFlow<Boolean> = _isCreatingConversation.asStateFlow()

    init {
        loadCurrentUserProfile()
        loadConversations()
        observeConversations()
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

    private fun loadConversations() {
        viewModelScope.launch {
            try {
                val conversations = conversationRepository.getUserConversations()

                // If user has no conversations, create a default one
                if (conversations.isEmpty() && auth.currentUser != null) {
                    val defaultConversationId =
                            conversationRepository.createConversation(
                                    title = "Welcome to Jetchat"
                            )

                    if (defaultConversationId != null) {
                        // Send a welcome message from AI assistant
                        conversationRepository.sendMessage(
                                conversationId = defaultConversationId,
                                content =
                                        "Welcome to Jetchat! This is your first conversation. You can create new conversations using the + button above.",
                                role = "assistant"
                        )

                        // Reload conversations after creating default one
                        val updatedConversations = conversationRepository.getUserConversations()
                        _conversations.value = updatedConversations
                    } else {
                        _conversations.value = emptyList()
                    }
                } else {
                    _conversations.value = conversations
                }
            } catch (e: Exception) {
                // Handle error
                _conversations.value = emptyList()
            }
        }
    }

    private fun observeConversations() {
        viewModelScope.launch {
            conversationRepository.listenToUserConversations().collect { conversations ->
                _conversations.value = conversations
            }
        }
    }

    fun createNewConversation(title: String, onSuccess: (String?) -> Unit) {
        viewModelScope.launch {
            _isCreatingConversation.value = true
            try {
                val conversationId =
                        conversationRepository.createConversation(title = title)
                onSuccess(conversationId)
                // Reload conversations after creating new one
                loadConversations()
            } catch (e: Exception) {
                onSuccess(null)
            } finally {
                _isCreatingConversation.value = false
            }
        }
    }

    fun refreshConversations() {
        loadConversations()
    }
}
