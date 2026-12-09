package com.example

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import com.example.notifications.VibeNotificationHelper
import com.example.notifications.VibeSyncWorker
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.TelegramStorageRepository
import com.example.data.VibeRepository
import com.example.data.authStateFlow
import com.example.ui.VibeViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.components.FloatingBottomNavigation
import com.example.ui.components.GlassCard
import com.example.ui.components.MainTab
import com.example.ui.components.MeshBackground
import com.example.ui.components.VibeButton
import com.example.ui.components.VibeButtonVariant
import com.example.ui.screens.ConversationScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.HubDetailScreen
import com.example.ui.screens.HubsScreen
import com.example.ui.screens.InboxScreen
import com.example.ui.screens.MeScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PostDetailScreen
import com.example.ui.screens.PulseScreen
import com.example.ui.screens.VibeModals
import com.example.ui.theme.VibeDestination
import com.example.ui.theme.VibeTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute {
    @Serializable data class PostDetail(val postId: String) : AppRoute
    @Serializable data class HubDetail(val hubId: String) : AppRoute
    @Serializable data class ConversationDetail(val conversationId: String) : AppRoute
    @Serializable data class StudentProfileDetail(val studentId: String) : AppRoute
}

class MainActivity : ComponentActivity() {
    private val pendingRoute = mutableStateOf<AppRoute?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        extractPendingRoute(intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            VibeTheme {
                AppNavigation(
                    pendingRoute = pendingRoute.value,
                    onRouteHandled = { pendingRoute.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractPendingRoute(intent)
    }

    private fun extractPendingRoute(intent: Intent?) {
        val routeType = intent?.getStringExtra(VibeNotificationHelper.EXTRA_ROUTE_TYPE)
        val entityId = intent?.getStringExtra(VibeNotificationHelper.EXTRA_ENTITY_ID)
        if (!routeType.isNullOrBlank() && !entityId.isNullOrBlank()) {
            when (routeType) {
                "conversation" -> pendingRoute.value = AppRoute.ConversationDetail(entityId)
                "post" -> pendingRoute.value = AppRoute.PostDetail(entityId)
            }
        }
    }
}

@Composable
fun AppNavigation(
    pendingRoute: AppRoute? = null,
    onRouteHandled: () -> Unit = {},
) {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        Box(modifier = Modifier.fillMaxSize()) {
            MeshBackground(destination = VibeDestination.Pulse)
            AuthScreen(onAuthSuccess = {})
        }
    } else {
        key(user.uid) {
            val viewModel: VibeViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        VibeViewModel(
                            repository = VibeRepository(db, auth),
                            telegramStorage = TelegramStorageRepository(),
                            currentUserId = user.uid,
                            initialDisplayName = user.displayName,
                            initialEmail = user.email,
                            appContext = app.applicationContext,
                        )
                    }
                }
            )
            VibeAppRoot(
                viewModel = viewModel,
                pendingRoute = pendingRoute,
                onRouteHandled = onRouteHandled
            )
        }
    }
}

@Composable
fun VibeAppRoot(
    viewModel: VibeViewModel,
    pendingRoute: AppRoute? = null,
    onRouteHandled: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var activeTab by remember { mutableStateOf(MainTab.Pulse) }
    val backStack = remember { mutableStateListOf<AppRoute>() }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val permissionLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { /* Handled gracefully */ }

        LaunchedEffect(state.currentUserId) {
            if (state.currentUserId.isNotBlank()) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }

    LaunchedEffect(pendingRoute) {
        if (pendingRoute != null) {
            when (pendingRoute) {
                is AppRoute.ConversationDetail -> {
                    activeTab = MainTab.Inbox
                    if (backStack.none { it == pendingRoute }) {
                        backStack.add(pendingRoute)
                    }
                }
                is AppRoute.PostDetail -> {
                    if (backStack.none { it == pendingRoute }) {
                        backStack.add(pendingRoute)
                    }
                }
                else -> {
                    if (backStack.none { it == pendingRoute }) {
                        backStack.add(pendingRoute)
                    }
                }
            }
            onRouteHandled()
        }
    }

    val topRoute = backStack.lastOrNull()

    LaunchedEffect(state.currentUserId, state.notificationsEnabled) {
        if (state.currentUserId.isNotBlank()) {
            if (state.notificationsEnabled) {
                VibeSyncWorker.schedule(context)
            } else {
                VibeSyncWorker.cancel(context)
            }
        }
    }

    val shouldSecureScreen = when {
        topRoute is AppRoute.ConversationDetail ->
            state.conversations.firstOrNull { it.id == topRoute.conversationId }?.requiresScreenshotProtection == true
        topRoute is AppRoute.PostDetail ->
            state.posts.firstOrNull { it.id == topRoute.postId }?.isAfterDark == true
        topRoute == null && activeTab == MainTab.Pulse &&
            state.feedFilter.contains("After-Dark", ignoreCase = true) -> true
        else -> false
    }

    DisposableEffect(shouldSecureScreen, context) {
        val window = (context as? Activity)?.window
        if (window != null) {
            if (shouldSecureScreen) {
                window.setFlags(
                    WindowManager.LayoutParams.FLAG_SECURE,
                    WindowManager.LayoutParams.FLAG_SECURE
                )
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    val destination = when {
        !state.finishedOnboarding -> VibeDestination.Pulse
        else -> when (activeTab) {
            MainTab.Pulse -> VibeDestination.Pulse
            MainTab.Hubs -> VibeDestination.Hubs
            MainTab.Discover -> VibeDestination.Discover
            MainTab.Inbox -> VibeDestination.Inbox
            MainTab.Me -> VibeDestination.Me
        }
    }

    if (backStack.isNotEmpty()) {
        BackHandler {
            backStack.removeAt(backStack.lastIndex)
        }
    } else if (state.finishedOnboarding && activeTab != MainTab.Pulse) {
        BackHandler {
            activeTab = MainTab.Pulse
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        MeshBackground(destination = destination)

        if (!state.ready) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else if (state.syncError != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                GlassCard(modifier = Modifier.widthIn(max = 460.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Cloud sync paused",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = state.syncError.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        VibeButton(
                            label = "Retry cloud sync",
                            variant = VibeButtonVariant.Primary,
                            onClick = { viewModel.seedWorkspaceIfNeeded() },
                            modifier = Modifier.fillMaxWidth()
                        )
                        VibeButton(
                            label = "Sign out",
                            variant = VibeButtonVariant.Outline,
                            onClick = { signOut(credentialManager, scope) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    val screenKey: Any = when {
                        topRoute != null -> topRoute
                        !state.finishedOnboarding -> "onboarding"
                        else -> activeTab
                    }

                    AnimatedContent(
                        targetState = screenKey,
                        transitionSpec = {
                            fadeIn(tween(220)) togetherWith fadeOut(tween(150))
                        },
                        label = "screen_transition"
                    ) { target ->
                        when (target) {
                            is AppRoute.PostDetail -> PostDetailScreen(
                                postId = target.postId,
                                state = state,
                                viewModel = viewModel,
                                onBack = { backStack.removeLastOrNull() },
                                onOpenConversation = { convoId ->
                                    activeTab = MainTab.Inbox
                                    backStack.clear()
                                    backStack.add(AppRoute.ConversationDetail(convoId))
                                }
                            )
                            is AppRoute.HubDetail -> HubDetailScreen(
                                hubId = target.hubId,
                                state = state,
                                viewModel = viewModel,
                                onBack = { backStack.removeLastOrNull() },
                                onOpenPost = { postId -> backStack.add(AppRoute.PostDetail(postId)) },
                                onOpenProfile = { studentId ->
                                    if (studentId == state.profile.id || studentId == state.currentUserId) {
                                        backStack.clear()
                                        activeTab = MainTab.Me
                                    } else {
                                        backStack.add(AppRoute.StudentProfileDetail(studentId))
                                    }
                                },
                                onOpenConversation = { convoId ->
                                    activeTab = MainTab.Inbox
                                    backStack.clear()
                                    backStack.add(AppRoute.ConversationDetail(convoId))
                                }
                            )
                            is AppRoute.ConversationDetail -> ConversationScreen(
                                conversationId = target.conversationId,
                                state = state,
                                viewModel = viewModel,
                                onBack = { backStack.removeLastOrNull() }
                            )
                            is AppRoute.StudentProfileDetail -> MeScreen(
                                state = state,
                                viewModel = viewModel,
                                viewedStudentId = target.studentId,
                                onBack = { backStack.removeLastOrNull() },
                                onOpenPost = { postId -> backStack.add(AppRoute.PostDetail(postId)) },
                                onOpenConversation = { convoId ->
                                    activeTab = MainTab.Inbox
                                    backStack.clear()
                                    backStack.add(AppRoute.ConversationDetail(convoId))
                                }
                            )
                            "onboarding" -> OnboardingScreen(
                                state = state,
                                viewModel = viewModel,
                            )
                            MainTab.Hubs -> HubsScreen(
                                state = state,
                                viewModel = viewModel,
                                onOpenHub = { hubId -> backStack.add(AppRoute.HubDetail(hubId)) }
                            )
                            MainTab.Discover -> DiscoverScreen(
                                state = state,
                                viewModel = viewModel,
                                onOpenConversation = { convoId ->
                                    activeTab = MainTab.Inbox
                                    backStack.clear()
                                    backStack.add(AppRoute.ConversationDetail(convoId))
                                }
                            )
                            MainTab.Inbox -> InboxScreen(
                                state = state,
                                viewModel = viewModel,
                                onOpenConversation = { convoId -> backStack.add(AppRoute.ConversationDetail(convoId)) }
                            )
                            MainTab.Me -> MeScreen(
                                state = state,
                                viewModel = viewModel,
                                viewedStudentId = null,
                                onBack = { activeTab = MainTab.Pulse },
                                onOpenPost = { postId -> backStack.add(AppRoute.PostDetail(postId)) },
                                onOpenConversation = { convoId ->
                                    activeTab = MainTab.Inbox
                                    backStack.clear()
                                    backStack.add(AppRoute.ConversationDetail(convoId))
                                }
                            )
                            else -> PulseScreen(
                                state = state,
                                viewModel = viewModel,
                                onOpenMe = { activeTab = MainTab.Me },
                                onOpenPost = { postId -> backStack.add(AppRoute.PostDetail(postId)) },
                                onOpenProfile = { studentId ->
                                    if (studentId == state.profile.id || studentId == state.currentUserId) {
                                        activeTab = MainTab.Me
                                    } else {
                                        backStack.add(AppRoute.StudentProfileDetail(studentId))
                                    }
                                },
                                onOpenConversation = { convoId ->
                                    activeTab = MainTab.Inbox
                                    backStack.clear()
                                    backStack.add(AppRoute.ConversationDetail(convoId))
                                }
                            )
                        }
                    }
                }
            }

            if (state.finishedOnboarding && topRoute == null) {
                FloatingBottomNavigation(
                    activeTab = activeTab,
                    requestCount = state.pendingRequestCount,
                    onSelect = { activeTab = it },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            AnimatedVisibility(
                visible = state.toastMessage != null,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 96.dp)
            ) {
                GlassCard(
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = state.toastMessage.orEmpty(),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                }
            }

            VibeModals(state = state, viewModel = viewModel)
        }
    }
}
