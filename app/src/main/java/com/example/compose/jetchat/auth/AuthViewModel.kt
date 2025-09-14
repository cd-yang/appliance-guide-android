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

package com.example.compose.jetchat.auth

import android.content.Context
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
        val isSignedIn: Boolean = false,
        val isLoading: Boolean = false,
        val errorMessage: String? = null
)

class AuthViewModel(private val context: Context? = null) : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val googleSignInManager = context?.let { GoogleSignInManager(it) }

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState = _uiState.asStateFlow()

    init {
        // Check if user is already signed in
        _uiState.value = _uiState.value.copy(isSignedIn = auth.currentUser != null)

        // Listen to auth state changes
        auth.addAuthStateListener { firebaseAuth ->
            _uiState.value = _uiState.value.copy(isSignedIn = firebaseAuth.currentUser != null)
        }
    }

    fun signIn(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _uiState.value =
                    _uiState.value.copy(errorMessage = "Email and password cannot be empty")
            return
        }

        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

        auth.signInWithEmailAndPassword(email, password).addOnCompleteListener { task ->
            _uiState.value = _uiState.value.copy(isLoading = false)
            if (task.isSuccessful) {
                _uiState.value = _uiState.value.copy(isSignedIn = true)
            } else {
                _uiState.value =
                        _uiState.value.copy(
                                errorMessage = task.exception?.message ?: "Sign in failed"
                        )
            }
        }
    }

    fun signUp(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _uiState.value =
                    _uiState.value.copy(errorMessage = "Email and password cannot be empty")
            return
        }

        if (password.length < 6) {
            _uiState.value =
                    _uiState.value.copy(errorMessage = "Password must be at least 6 characters")
            return
        }

        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

        auth.createUserWithEmailAndPassword(email, password).addOnCompleteListener { task ->
            _uiState.value = _uiState.value.copy(isLoading = false)
            if (task.isSuccessful) {
                _uiState.value = _uiState.value.copy(isSignedIn = true)
            } else {
                _uiState.value =
                        _uiState.value.copy(
                                errorMessage = task.exception?.message ?: "Sign up failed"
                        )
            }
        }
    }

    private fun firebaseAuthWithGoogle(idToken: String) {
        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

        val credential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credential).addOnCompleteListener { task ->
            _uiState.value = _uiState.value.copy(isLoading = false)
            if (task.isSuccessful) {
                _uiState.value = _uiState.value.copy(isSignedIn = true)
            } else {
                _uiState.value =
                        _uiState.value.copy(
                                errorMessage = task.exception?.message ?: "Google sign in failed"
                        )
            }
        }
    }

    fun signInWithGoogle() {
        if (googleSignInManager == null) {
            _uiState.value = _uiState.value.copy(errorMessage = "Google Sign-In not available")
            return
        }

        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

        viewModelScope.launch {
            val result = googleSignInManager.signIn()
            result.fold(
                    onSuccess = { idToken -> firebaseAuthWithGoogle(idToken) },
                    onFailure = { exception ->
                        val errorMessage =
                                when (exception) {
                                    is NoCredentialException -> {
                                        "No Google accounts found on this device. Please add a Google account in your device settings and try again."
                                    }
                                    is kotlinx.coroutines.CancellationException -> {
                                        "Google sign-in was cancelled"
                                    }
                                    else -> {
                                        "Google sign-in failed: ${exception.message ?: "Unknown error"}"
                                    }
                                }
                        _uiState.value =
                                _uiState.value.copy(isLoading = false, errorMessage = errorMessage)
                    }
            )
        }
    }

    fun signOut() {
        viewModelScope.launch {
            auth.signOut()
            googleSignInManager?.signOut()
            _uiState.value = _uiState.value.copy(isSignedIn = false)
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }
}
