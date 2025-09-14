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

package com.example.compose.jetchat.components

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.annotation.DrawableRes
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment.Companion.CenterStart
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.compose.jetchat.R
import com.example.compose.jetchat.theme.JetchatTheme
import com.example.compose.jetchat.widget.WidgetReceiver

@Composable
fun JetchatDrawerContent(
        onProfileClicked: (String) -> Unit,
        onChatClicked: (String) -> Unit,
        selectedMenu: String = "composers"
) {
    val drawerViewModel: DrawerViewModel = viewModel()
    val currentUserProfile by drawerViewModel.currentUserProfile.observeAsState()
    val isLoading by drawerViewModel.isLoading.observeAsState(false)
    val conversations by drawerViewModel.conversations.collectAsStateWithLifecycle()
    val isCreatingConversation by
            drawerViewModel.isCreatingConversation.collectAsStateWithLifecycle()
    var showNewConversationDialog by remember { mutableStateOf(false) }

    // Use windowInsetsTopHeight() to add a spacer which pushes the drawer content
    // below the status bar (y-axis)
    Column {
        Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
        DrawerHeader()
        DividerItem()

        // Chats section with New Conversation button
        Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp),
                verticalAlignment = CenterVertically
        ) {
            Text(
                    "Chats",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f).padding(vertical = 16.dp)
            )
            Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "New Conversation",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp).clickable { showNewConversationDialog = true }
            )
        }

        // Display conversations from Firestore
        if (conversations.isEmpty()) {
            // Show placeholder when no conversations
            Box(
                    modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 28.dp),
                    contentAlignment = androidx.compose.ui.Alignment.Center
            ) {
                Text(
                        "No conversations yet",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            conversations.forEach { conversation ->
                ChatItem(text = conversation.title, selected = selectedMenu == conversation.id) {
                    onChatClicked(conversation.id)
                }
            }
        }

        // // Keep hardcoded items as fallback
        // if (conversations.none { it.id == "composers" }) {
        //     ChatItem("composers", selectedMenu == "composers") { onChatClicked("composers") }
        // }
        // if (conversations.none { it.id == "droidcon-nyc" }) {
        //     ChatItem("droidcon-nyc", selectedMenu == "droidcon-nyc") {
        //         onChatClicked("droidcon-nyc")
        //     }
        // }

        DividerItem(modifier = Modifier.padding(horizontal = 28.dp))
        // DrawerItemHeader("Profiles")

        if (isLoading) {
            // Show loading indicator while fetching user data
            Box(
                    modifier = Modifier.height(56.dp).fillMaxWidth().padding(horizontal = 12.dp),
                    contentAlignment = androidx.compose.ui.Alignment.Center
            ) {
                CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.primary
                )
            }
        } else {
            // Show user profile from Firestore
            currentUserProfile?.let { profile ->
                ProfileItemWithUrl(
                        "Profile",
                        profile.avatarUrl,
                        null, // No longer use photo resource
                        profile.name,
                        selectedMenu == profile.userId,
                ) { onProfileClicked(profile.userId) }
            }
        }

        //        ProfileItem(
        //            "Taylor Brooks", colleagueProfile.photo,
        //            selectedMenu == colleagueProfile.userId,
        //        ) {
        //            onProfileClicked(colleagueProfile.userId)
        //        }
        if (widgetAddingIsSupported(LocalContext.current)) {
            DividerItem(modifier = Modifier.padding(horizontal = 28.dp))
            DrawerItemHeader("Settings")
            WidgetDiscoverability()
        }
    }

    // New Conversation Dialog
    if (showNewConversationDialog) {
        NewConversationDialog(
                onDismiss = { showNewConversationDialog = false },
                onConfirm = { title ->
                    drawerViewModel.createNewConversation(title) { conversationId ->
                        if (conversationId != null) {
                            showNewConversationDialog = false
                            onChatClicked(conversationId)
                        }
                    }
                },
                isCreating = isCreatingConversation
        )
    }
}

@Composable
private fun DrawerHeader() {
    Row(modifier = Modifier.padding(16.dp), verticalAlignment = CenterVertically) {
        JetchatIcon(
                contentDescription = null,
                modifier = Modifier.size(24.dp),
        )
        Image(
                painter = painterResource(id = R.drawable.jetchat_logo),
                contentDescription = null,
                modifier = Modifier.padding(start = 8.dp),
        )
    }
}

@Composable
private fun DrawerItemHeader(text: String) {
    Box(
            modifier = Modifier.heightIn(min = 52.dp).padding(horizontal = 28.dp),
            contentAlignment = CenterStart,
    ) {
        Text(
                text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ChatItem(text: String, selected: Boolean, onChatClicked: () -> Unit) {
    val background =
            if (selected) {
                Modifier.background(MaterialTheme.colorScheme.primaryContainer)
            } else {
                Modifier
            }
    Row(
            modifier =
                    Modifier.height(56.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .clip(CircleShape)
                            .then(background)
                            .clickable(onClick = onChatClicked),
            verticalAlignment = CenterVertically,
    ) {
        val iconTint =
                if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
        Icon(
                painter = painterResource(id = R.drawable.ic_jetchat),
                tint = iconTint,
                modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 16.dp),
                contentDescription = null,
        )
        Text(
                text,
                style = MaterialTheme.typography.bodyMedium,
                color =
                        if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                modifier = Modifier.padding(start = 12.dp),
        )
    }
}

@Composable
private fun ProfileItem(
        text: String,
        @DrawableRes profilePic: Int?,
        selected: Boolean = false,
        onProfileClicked: () -> Unit
) {
    ProfileItemWithUrl(text, null, null, null, selected, onProfileClicked)
}

@Composable
private fun ProfileItemWithUrl(
        text: String,
        imageUrl: String?,
        @DrawableRes fallbackPic: Int?,
        username: String? = null,
        selected: Boolean = false,
        onProfileClicked: () -> Unit
) {
    val background =
            if (selected) {
                Modifier.background(MaterialTheme.colorScheme.primaryContainer)
            } else {
                Modifier
            }
    Row(
            modifier =
                    Modifier.height(56.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .clip(CircleShape)
                            .then(background)
                            .clickable(onClick = onProfileClicked),
            verticalAlignment = CenterVertically,
    ) {
        val paddingSizeModifier =
                Modifier.padding(start = 16.dp, top = 16.dp, bottom = 16.dp)
                        .size(24.dp)
                        .clip(CircleShape)

        if (!imageUrl.isNullOrBlank()) {
            NetworkImage(
                    imageUrl = imageUrl,
                    contentDescription = null,
                    modifier = paddingSizeModifier,
                    contentScale = ContentScale.Crop,
                    fallbackResource = fallbackPic
            )
        } else if (!username.isNullOrBlank()) {
            // Use username-based avatar
            UsernameAvatarSmall(username = username, modifier = paddingSizeModifier)
        } else {
            // Show a default placeholder
            Spacer(modifier = paddingSizeModifier)
        }
        Text(
                text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 12.dp),
        )
    }
}

@Composable
fun DividerItem(modifier: Modifier = Modifier) {
    HorizontalDivider(
            modifier = modifier,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
    )
}

@Composable
private fun NewConversationDialog(
        onDismiss: () -> Unit,
        onConfirm: (String) -> Unit,
        isCreating: Boolean
) {
    var conversationTitle by remember { mutableStateOf("") }

    AlertDialog(
            onDismissRequest = { if (!isCreating) onDismiss() },
            title = { Text("New Conversation") },
            text = {
                Column {
                    Text(
                            "Enter a title for the new conversation",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(bottom = 16.dp)
                    )
                    OutlinedTextField(
                            value = conversationTitle,
                            onValueChange = { conversationTitle = it },
                            label = { Text("Title") },
                            singleLine = true,
                            enabled = !isCreating,
                            modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                        onClick = {
                            if (conversationTitle.isNotBlank()) {
                                onConfirm(conversationTitle)
                            }
                        },
                        enabled = conversationTitle.isNotBlank() && !isCreating
                ) {
                    if (isCreating) {
                        CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                        )
                    } else {
                        Text("Create")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss, enabled = !isCreating) { Text("Cancel") }
            }
    )
}

@Composable
@Preview
fun DrawerPreview() {
    JetchatTheme { Surface { Column { JetchatDrawerContent({}, {}) } } }
}

@Composable
@Preview
fun DrawerPreviewDark() {
    JetchatTheme(isDarkTheme = true) { Surface { Column { JetchatDrawerContent({}, {}) } } }
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
private fun WidgetDiscoverability() {
    val context = LocalContext.current
    Row(
            modifier =
                    Modifier.height(56.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .clip(CircleShape)
                            .clickable(onClick = { addWidgetToHomeScreen(context) }),
            verticalAlignment = CenterVertically,
    ) {
        Text(
                stringResource(id = R.string.add_widget_to_home_page),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 12.dp),
        )
    }
}

@RequiresApi(Build.VERSION_CODES.O)
private fun addWidgetToHomeScreen(context: Context) {
    val appWidgetManager = AppWidgetManager.getInstance(context)
    val myProvider = ComponentName(context, WidgetReceiver::class.java)
    if (widgetAddingIsSupported(context)) {
        appWidgetManager.requestPinAppWidget(myProvider, null, null)
    }
}

@ChecksSdkIntAtLeast(api = Build.VERSION_CODES.O)
private fun widgetAddingIsSupported(context: Context): Boolean {
    return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported
}

@Composable
private fun UsernameAvatarSmall(username: String, modifier: Modifier = Modifier) {
    val firstLetter = username.take(1).uppercase()
    val backgroundColor = getAvatarColor(username)

    Box(
            modifier = modifier.background(backgroundColor, CircleShape),
            contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        Text(
                text = firstLetter,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimary,
                fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun getAvatarColor(username: String): Color {
    val colors =
            listOf(
                    MaterialTheme.colorScheme.primary,
                    MaterialTheme.colorScheme.secondary,
                    MaterialTheme.colorScheme.tertiary,
                    MaterialTheme.colorScheme.error,
                    MaterialTheme.colorScheme.outline
            )
    val index = username.hashCode().mod(colors.size)
    return colors[index]
}
