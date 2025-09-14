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

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun AuthScreen(onAuthSuccess: () -> Unit, authViewModel: AuthViewModel? = null) {
    val context = LocalContext.current
    val viewModel: AuthViewModel =
            authViewModel ?: viewModel(factory = AuthViewModelFactory(context))
    var isLoginScreen by remember { mutableStateOf(true) }
    val uiState by viewModel.uiState.collectAsState()

    if (isLoginScreen) {
        LoginScreen(
                onLoginClick = { email, password -> viewModel.signIn(email, password) },
                onNavigateToSignUp = {
                    isLoginScreen = false
                    viewModel.clearError()
                },
                authViewModel = viewModel
        )
    } else {
        RegistrationScreen(
                onSignUpClick = { email, password -> viewModel.signUp(email, password) },
                onNavigateToSignIn = {
                    isLoginScreen = true
                    viewModel.clearError()
                },
                authViewModel = viewModel
        )
    }

    // Navigate to main app when user is authenticated
    LaunchedEffect(uiState.isSignedIn) {
        if (uiState.isSignedIn) {
            onAuthSuccess()
        }
    }
}
