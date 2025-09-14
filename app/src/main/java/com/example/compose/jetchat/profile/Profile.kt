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

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.rememberNestedScrollInteropConnection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.compose.jetchat.FunctionalityNotAvailablePopup
import com.example.compose.jetchat.R
import com.example.compose.jetchat.components.AnimatingFabContent
import com.example.compose.jetchat.components.baselineHeight
import com.example.compose.jetchat.data.colleagueProfile
import com.example.compose.jetchat.theme.JetchatTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun ProfileScreen(
        userData: ProfileScreenState?,
        nestedScrollInteropConnection: NestedScrollConnection =
                rememberNestedScrollInteropConnection(),
        onSignOut: (() -> Unit)? = null,
) {
    var functionalityNotAvailablePopupShown by remember { mutableStateOf(false) }
    if (functionalityNotAvailablePopupShown) {
        FunctionalityNotAvailablePopup { functionalityNotAvailablePopupShown = false }
    }

    // Handle null userData
    if (userData == null) {
        ProfileError()
        return
    }

    val scrollState = rememberScrollState()

    BoxWithConstraints(
            modifier =
                    Modifier.fillMaxSize()
                            .nestedScroll(nestedScrollInteropConnection)
                            .systemBarsPadding(),
    ) {
        Surface {
            Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(scrollState),
            ) {
                ProfileHeader(
                        scrollState,
                        userData,
                        this@BoxWithConstraints.maxHeight,
                )
                UserInfoFields(userData, this@BoxWithConstraints.maxHeight, onSignOut)
            }
        }

        val fabExtended by remember { derivedStateOf { scrollState.value == 0 } }
        ProfileFab(
                extended = fabExtended,
                userIsMe = true, // userData.isMe(),
                modifier =
                        Modifier.align(Alignment.BottomEnd)
                                // Offsets the FAB to compensate for CoordinatorLayout collapsing
                                // behaviour
                                .offset(y = ((-100).dp)),
                onFabClicked = { functionalityNotAvailablePopupShown = true },
        )
    }
}

@Composable
private fun UserInfoFields(
        userData: ProfileScreenState,
        containerHeight: Dp,
        onSignOut: (() -> Unit)? = null
) {
    Column {
        Spacer(modifier = Modifier.height(8.dp))

        Name(userData)

        // Display bio if available
        userData.bio?.let { bio ->
            if (bio.isNotBlank()) {
                ProfileProperty("Bio", bio)
            }
        }

        // Display email if available
        userData.email?.let { email ->
            if (email.isNotBlank()) {
                ProfileProperty("Email", email)
            }
        }

        //        ProfileProperty(stringResource(R.string.display_name), userData.displayName)

        //        ProfileProperty(stringResource(R.string.status), userData.status)

        //        ProfileProperty(stringResource(R.string.twitter), userData.twitter, isLink = true)

        //        userData.timeZone?.let {
        //            ProfileProperty(stringResource(R.string.timezone), userData.timeZone)
        //        }

        // Add sign-out button if onSignOut is provided
        if (onSignOut != null) {
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            ) { Text("Sign Out") }
        }

        // Add a spacer that always shows part (320.dp) of the fields list regardless of the device,
        // in order to always leave some content at the top.
        Spacer(Modifier.height((containerHeight - 320.dp).coerceAtLeast(0.dp)))
    }
}

@Composable
private fun Name(userData: ProfileScreenState, modifier: Modifier = Modifier) {
    Text(
            text = userData.name,
            modifier = modifier.padding(horizontal = 16.dp).padding(bottom = 20.dp),
            style = MaterialTheme.typography.headlineSmall,
    )
}

@Composable
private fun ProfileHeader(scrollState: ScrollState, data: ProfileScreenState, containerHeight: Dp) {
    val offset = (scrollState.value / 2)
    val offsetDp = with(LocalDensity.current) { offset.toDp() }

    val imageModifier =
            Modifier.heightIn(max = containerHeight / 2)
                    .fillMaxWidth()
                    .padding(
                            start = 16.dp,
                            top = offsetDp,
                            end = 16.dp,
                    )
                    .clip(CircleShape)

    if (!data.avatarUrl.isNullOrBlank()) {
        // Use network image from avatarUrl
        AsyncImage(
                model = data.avatarUrl,
                contentDescription = null,
                modifier = imageModifier,
                contentScale = ContentScale.Crop
        )
    } else {
        // Use username-based avatar
        UsernameAvatar(username = data.name, modifier = imageModifier)
    }
}

@Composable
private fun UsernameAvatar(username: String, modifier: Modifier = Modifier) {
    val firstLetter = username.take(1).uppercase()
    val backgroundColor = getAvatarColor(username)

    Box(
            modifier = modifier.background(backgroundColor, CircleShape),
            contentAlignment = Alignment.Center
    ) {
        Text(
                text = firstLetter,
                style = MaterialTheme.typography.headlineLarge,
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

@Composable
fun ProfileProperty(label: String, value: String, isLink: Boolean = false) {
    Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
        HorizontalDivider()
        Text(
                text = label,
                modifier = Modifier.baselineHeight(24.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val style =
                if (isLink) {
                    MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    MaterialTheme.typography.bodyLarge
                }
        Text(
                text = value,
                modifier = Modifier.baselineHeight(24.dp),
                style = style,
        )
    }
}

@Composable
fun ProfileError() {
    Text(stringResource(R.string.profile_error))
}

@Composable
fun ProfileFab(
        extended: Boolean,
        userIsMe: Boolean,
        modifier: Modifier = Modifier,
        onFabClicked: () -> Unit = {}
) {
    key(userIsMe) {
        // Prevent multiple invocations to execute during composition
        FloatingActionButton(
                onClick = onFabClicked,
                modifier =
                        modifier.padding(16.dp)
                                .navigationBarsPadding()
                                .height(48.dp)
                                .widthIn(min = 48.dp),
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
        ) {
            AnimatingFabContent(
                    icon = {
                        Icon(
                                painter =
                                        painterResource(
                                                id =
                                                        if (userIsMe) R.drawable.ic_create
                                                        else R.drawable.ic_chat
                                        ),
                                contentDescription =
                                        stringResource(
                                                if (userIsMe) R.string.edit_profile
                                                else R.string.message,
                                        ),
                        )
                    },
                    text = {
                        Text(
                                text =
                                        stringResource(
                                                id =
                                                        if (userIsMe) R.string.edit_profile
                                                        else R.string.message,
                                        ),
                        )
                    },
                    extended = extended,
            )
        }
    }
}

@Preview(widthDp = 640, heightDp = 360)
@Composable
fun ConvPreviewLandscapeMeDefault() {
    JetchatTheme { ProfileScreen(colleagueProfile) }
}

@Preview(widthDp = 360, heightDp = 480)
@Composable
fun ConvPreviewPortraitMeDefault() {
    JetchatTheme { ProfileScreen(colleagueProfile) }
}

@Preview(widthDp = 360, heightDp = 480)
@Composable
fun ConvPreviewPortraitOtherDefault() {
    JetchatTheme { ProfileScreen(colleagueProfile) }
}

@Preview(widthDp = 360, heightDp = 480)
@Composable
fun ConvPreviewPortraitNullData() {
    JetchatTheme { ProfileScreen(null) }
}

@Preview
@Composable
fun ProfileFabPreview() {
    JetchatTheme { ProfileFab(extended = true, userIsMe = false) }
}
