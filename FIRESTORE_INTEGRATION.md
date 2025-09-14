# Firestore Integration for Jetchat

This document explains how the Firestore integration works in the Jetchat sample app for fetching real user data from the `/profiles/{uid}` path.

## Overview

The app now integrates with Firebase Firestore to fetch real user profile data instead of using hardcoded fake data. The integration includes:

- **UserProfile data model** - Maps to Firestore document structure
- **UserProfileRepository** - Handles Firestore operations
- **ProfileMapper** - Converts between Firestore and UI models
- **DrawerViewModel** - Manages user profile state for the drawer
- **NetworkImage component** - Loads profile images from URLs
- **ProfileInitializer** - Sets up user profiles in Firestore

## Firestore Document Structure

The user profiles are stored in Firestore at the path `/profiles/{uid}` with the following fields:

```json
{
  "id": "550la3q85wZ5hoqoid1YrqYHIHi2",
  "username": "CD Yang",
  "avatar_url": "https://lh3.googleusercontent.com/a/ACg8ocJxPUE2IBIT-w5bu_A6blMXOQC5VutK0FH696oblZt_MxHNJw=s96-c",
  "created_at": "2025-04-21T13:22:39.566Z",
  "updated_at": "2025-04-21T13:22:39.566Z",
  "display_name": "CD Yang",
  "status": "Online",
  "position": "Android Developer",
  "twitter": "twitter.com/cdyang",
  "time_zone": "In your timezone"
}
```

## Key Components

### 1. UserProfile Data Class

```kotlin
data class UserProfile(
    @PropertyName("id") val id: String = "",
    @PropertyName("username") val username: String = "",
    @PropertyName("avatar_url") val avatarUrl: String? = null,
    @PropertyName("created_at") val createdAt: Timestamp? = null,
    @PropertyName("updated_at") val updatedAt: Timestamp? = null,
    // Additional fields...
)
```

### 2. UserProfileRepository

Handles all Firestore operations:

```kotlin
class UserProfileRepository {
    suspend fun getUserProfile(uid: String): UserProfile?
    fun getUserProfileFlow(uid: String): Flow<UserProfile?>
    fun listenToUserProfile(uid: String): Flow<UserProfile?>
    suspend fun updateUserProfile(uid: String, profile: UserProfile): Boolean
    suspend fun createUserProfile(uid: String, profile: UserProfile): Boolean
}
```

### 3. DrawerViewModel

Manages the current user's profile state:

```kotlin
class DrawerViewModel : ViewModel() {
    val currentUserProfile: LiveData<ProfileScreenState>
    val isLoading: LiveData<Boolean>
    
    fun refreshCurrentUserProfile()
}
```

### 4. NetworkImage Component

Loads profile images from URLs with fallback:

```kotlin
@Composable
fun NetworkImage(
    imageUrl: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    fallbackResource: Int? = null
)
```

## Usage

### 1. Automatic Profile Initialization

When a user signs in or signs up, their profile is automatically created/updated in Firestore:

```kotlin
// In AuthViewModel
auth.signInWithEmailAndPassword(email, password)
    .addOnCompleteListener { task ->
        if (task.isSuccessful) {
            // Profile is automatically initialized
            ProfileInitializer.initializeCurrentUserProfile()
        }
    }
```

### 2. Loading User Profile in Drawer

The drawer automatically loads the current user's profile from Firestore:

```kotlin
@Composable
fun JetchatDrawerContent(...) {
    val drawerViewModel: DrawerViewModel = viewModel()
    val currentUserProfile by drawerViewModel.currentUserProfile
    val isLoading by drawerViewModel.isLoading
    
    // Shows loading indicator while fetching
    if (isLoading) {
        CircularProgressIndicator()
    } else {
        // Shows user profile with real data
        currentUserProfile?.let { profile ->
            ProfileItemWithUrl(
                "${profile.name} (you)", 
                profile.avatarUrl,
                profile.photo,
                selectedMenu == profile.userId
            ) {
                onProfileClicked(profile.userId)
            }
        }
    }
}
```

### 3. Manual Profile Management

You can manually create, update, or fetch profiles:

```kotlin
// Create a sample profile
ProfileInitializer.createSampleProfile(
    uid = "user123",
    username = "John Doe",
    avatarUrl = "https://example.com/avatar.jpg"
)

// Update user profile
ProfileInitializer.updateUserProfile(
    uid = "user123",
    username = "John Smith",
    status = "Away",
    position = "Senior Developer"
)

// Get user profile
val repository = UserProfileRepository(FirebaseFirestore.getInstance())
val profile = repository.getUserProfile("user123")
```

## Dependencies Added

The following dependencies were added to support the Firestore integration:

```kotlin
// In app/build.gradle.kts
dependencies {
    // Firebase dependencies
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-auth-ktx")
    implementation("com.google.firebase:firebase-analytics-ktx")
    implementation("com.google.firebase:firebase-firestore-ktx")
    
    // Image loading
    implementation("io.coil-kt:coil-compose:2.5.0")
}
```

## Error Handling

The integration includes comprehensive error handling:

1. **Network failures** - Falls back to local profile data
2. **Missing profiles** - Creates new profile or uses fallback
3. **Image loading failures** - Shows fallback avatar image
4. **Authentication errors** - Gracefully handles auth state changes

## Testing

To test the integration:

1. **Set up Firestore** - Ensure your Firebase project has Firestore enabled
2. **Add test data** - Use the ProfileInitializer to create sample profiles
3. **Test authentication** - Sign in/up to trigger profile creation
4. **Verify data loading** - Check that the drawer shows real user data

## Future Enhancements

Potential improvements for the integration:

1. **Real-time updates** - Use `listenToUserProfile()` for live updates
2. **Offline support** - Enable Firestore offline persistence
3. **Image caching** - Implement better image caching strategies
4. **Profile editing** - Add UI for users to edit their profiles
5. **Multiple profiles** - Support loading other users' profiles

## Troubleshooting

Common issues and solutions:

1. **Profile not loading** - Check Firestore security rules
2. **Images not showing** - Verify image URLs and network permissions
3. **Authentication errors** - Ensure Firebase Auth is properly configured
4. **Build errors** - Make sure all dependencies are properly added

For more information, refer to the [Firebase Firestore documentation](https://firebase.google.com/docs/firestore).
