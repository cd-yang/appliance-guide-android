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
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import kotlinx.coroutines.CancellationException

class GoogleSignInManager(private val context: Context) {
    private val credentialManager = CredentialManager.create(context)

    // Web client ID from google-services.json
    private val webClientId =
            "951244817935-oks7abn0vp2jcfebsb9lopu0mvnaet3u.apps.googleusercontent.com"

    suspend fun signIn(): Result<String> {
        // 首先尝试获取已授权的账户
        return try {
            signInWithAuthorizedAccounts()
        } catch (e: NoCredentialException) {
            Log.d(TAG, "No authorized accounts found, trying all accounts")
            try {
                signInWithAllAccounts()
            } catch (e2: Exception) {
                Log.e(TAG, "Sign-in failed with all accounts", e2)
                Result.failure(e2)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Initial sign-in attempt failed", e)
            Result.failure(e)
        }
    }

    private suspend fun signInWithAuthorizedAccounts(): Result<String> {
        return performSignIn(filterByAuthorizedAccounts = true)
    }

    private suspend fun signInWithAllAccounts(): Result<String> {
        return performSignIn(filterByAuthorizedAccounts = false)
    }

    private suspend fun performSignIn(filterByAuthorizedAccounts: Boolean): Result<String> {
        return try {
            val googleIdOption =
                    GetGoogleIdOption.Builder()
                            .setServerClientId(webClientId)
                            .setFilterByAuthorizedAccounts(filterByAuthorizedAccounts)
                            .setAutoSelectEnabled(false)
                            .build()

            val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()

            val result =
                    credentialManager.getCredential(
                            request = request,
                            context = context,
                    )

            handleSignIn(result)
        } catch (e: CancellationException) {
            Log.d(TAG, "Sign-in was cancelled")
            Result.failure(e)
        } catch (e: NoCredentialException) {
            Log.w(TAG, "No credentials available (filterByAuthorized: $filterByAuthorizedAccounts)")
            throw e // 重新抛出让调用者处理
        } catch (e: GetCredentialException) {
            Log.e(TAG, "Credential error: ${e.message}", e)
            Result.failure(e)
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error during sign-in", e)
            Result.failure(e)
        }
    }

    private fun handleSignIn(result: GetCredentialResponse): Result<String> {
        return try {
            when (val credential = result.credential) {
                is CustomCredential -> {
                    if (credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                    ) {
                        val googleIdTokenCredential =
                                GoogleIdTokenCredential.createFrom(credential.data)
                        Result.success(googleIdTokenCredential.idToken)
                    } else {
                        Log.e(TAG, "Unexpected type of credential")
                        Result.failure(RuntimeException("Unexpected type of credential"))
                    }
                }
                else -> {
                    Log.e(TAG, "Unexpected type of credential")
                    Result.failure(RuntimeException("Unexpected type of credential"))
                }
            }
        } catch (e: GoogleIdTokenParsingException) {
            Log.e(TAG, "Received an invalid google id token response", e)
            Result.failure(e)
        }
    }

    suspend fun signOut() {
        try {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (e: Exception) {
            Log.e(TAG, "Failed to clear credential state", e)
        }
    }

    companion object {
        private const val TAG = "GoogleSignInManager"
    }
}
