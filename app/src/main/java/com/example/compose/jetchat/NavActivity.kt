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

package com.example.compose.jetchat

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.material3.DrawerValue.Closed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.viewinterop.AndroidViewBinding
import androidx.core.os.bundleOf
import androidx.core.view.ViewCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import com.example.compose.jetchat.auth.AuthScreen
import com.example.compose.jetchat.components.DrawerViewModel
import com.example.compose.jetchat.components.JetchatDrawer
import com.example.compose.jetchat.databinding.ContentMainBinding
import kotlinx.coroutines.launch

/** Main activity for the app. */
class NavActivity : AppCompatActivity() {
    private val viewModel: MainViewModel by viewModels()

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        ViewCompat.setOnApplyWindowInsetsListener(window.decorView) { _, insets -> insets }

        setContentView(
                ComposeView(this).apply {
                    consumeWindowInsets = false
                    setContent {
                        val isAuthenticated by
                                viewModel.isAuthenticated.collectAsStateWithLifecycle()

                        if (isAuthenticated) {
                            val drawerState = rememberDrawerState(initialValue = Closed)
                            val drawerOpen by
                                    viewModel.drawerShouldBeOpened.collectAsStateWithLifecycle()

                            val drawerViewModel: DrawerViewModel =
                                    androidx.lifecycle.viewmodel.compose.viewModel()
                            val conversations by
                                    drawerViewModel.conversations.collectAsStateWithLifecycle()
                            var selectedMenu by
                                    remember(conversations) {
                                        mutableStateOf(
                                                conversations.firstOrNull()?.id ?: "composers"
                                        )
                                    }

                            // Navigate to first conversation on app start
                            LaunchedEffect(conversations) {
                                if (conversations.isNotEmpty() && selectedMenu.isEmpty()) {
                                    val firstConversationId = conversations.first().id
                                    val bundle = bundleOf("conversationId" to firstConversationId)
                                    findNavController().navigate(R.id.nav_home, bundle)
                                    selectedMenu = firstConversationId
                                }
                            }
                            if (drawerOpen) {
                                // Open drawer and reset state in VM.
                                LaunchedEffect(Unit) {
                                    // wrap in try-finally to handle interruption whiles opening
                                    // drawer
                                    try {
                                        drawerState.open()
                                    } finally {
                                        viewModel.resetOpenDrawerAction()
                                    }
                                }
                            }

                            val scope = rememberCoroutineScope()

                            JetchatDrawer(
                                    drawerState = drawerState,
                                    selectedMenu = selectedMenu,
                                    onChatClicked = { conversationId ->
                                        val bundle = bundleOf("conversationId" to conversationId)
                                        findNavController().navigate(R.id.nav_home, bundle)
                                        scope.launch { drawerState.close() }
                                        selectedMenu = conversationId
                                    },
                                    onProfileClicked = {
                                        val bundle = bundleOf("userId" to it)
                                        findNavController().navigate(R.id.nav_profile, bundle)
                                        scope.launch { drawerState.close() }
                                        selectedMenu = it
                                    },
                            ) { AndroidViewBinding(ContentMainBinding::inflate) }
                        } else {
                            AuthScreen(
                                    onAuthSuccess = {
                                        // Authentication successful, the UI will automatically
                                        // update
                                        // due to the auth state listener in MainViewModel
                                    }
                            )
                        }
                    }
                },
        )
    }

    override fun onSupportNavigateUp(): Boolean {
        return findNavController().navigateUp() || super.onSupportNavigateUp()
    }

    /** See https://issuetracker.google.com/142847973 */
    private fun findNavController(): NavController {
        val navHostFragment =
                supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        return navHostFragment.navController
    }
}
