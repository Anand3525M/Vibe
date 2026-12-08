package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import com.example.ai.VibeAiRepository
import com.example.ai.configureAppCheck
import com.example.data.VibeRepository
import com.example.data.authStateFlow
import com.example.ui.VibeViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.components.FloatingBottomNavigation
import com.example.ui.components.GlassCard
import com.example.ui.components.MainTab
import com.example.ui.components.MeshBackground
import com.example.ui.components.PrototypeBanner
import com.example.ui.components.VibeButton
import com.example.ui.components.VibeButtonVariant
import com.example.ui.screens.AboutScreen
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
    @Serializable data object About : AppRoute
    @Serializable data class PostDetail(val postId: String) : AppRoute
    @Serializable data class HubDetail(val hubId: String) : AppRoute
    @Serializable data class ConversationDetail(val conversationId: String) : AppRoute
    @Serializable data class StudentProfileDetail(val studentId: String) : AppRoute
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before rendering UI or creating ViewModels.
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            VibeTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation() {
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
                            aiRepository = VibeAiRepository(),
                            currentUserId = user.uid,
                            initialDisplayName = user.displayName,
                            initialEmail = user.email,
                        )
                    }
                }
            )
            VibeAppRoot(viewModel = viewModel)
        }
    }
}

@Composable
fun VibeAppRoot(viewModel: VibeViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var activeTab by remember { mutableStateOf(MainTab.Pulse) }
    val backStack = remember { mutableStateListOf<AppRoute>() }

    val topRoute = backStack.lastOrNull()
    val destination = when {
        topRoute is AppRoute.About -> VibeDestination.About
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
                            label = "Retry Firestore sync",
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
                if (!state.bannerDismissed && topRoute !is AppRoute.About) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Box(modifier = Modifier.widthIn(max = 520.dp)) {
                            PrototypeBanner(
                                onAbout = { backStack.add(AppRoute.About) },
                                onDismiss = { viewModel.dismissBanner() }
                            )
                        }
                    }
                }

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
                            is AppRoute.About -> AboutScreen(
                                onClose = { backStack.removeLastOrNull() }
                            )
                            is AppRoute.PostDetail -> PostDetailScreen(
                                postId = target.postId,
                                state = state,
                                viewModel = viewModel,
                                onBack = {
                                    viewModel.clearThreadRecap()
                                    backStack.removeLastOrNull()
                                },
                                onOpenConversation = { convoId ->
                                    viewModel.clearThreadRecap()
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
                                onBack = {
                                    viewModel.clearIcebreakers()
                                    backStack.removeLastOrNull()
                                }
                            )
                            is AppRoute.StudentProfileDetail -> MeScreen(
                                state = state,
                                viewModel = viewModel,
                                viewedStudentId = target.studentId,
                                onBack = { backStack.removeLastOrNull() },
                                onOpenAbout = { backStack.add(AppRoute.About) },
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
                                onOpenAbout = { backStack.add(AppRoute.About) }
                            )
                            MainTab.Hubs -> HubsScreen(
                                state = state,
                                viewModel = viewModel,
                                onOpenAbout = { backStack.add(AppRoute.About) },
                                onOpenHub = { hubId -> backStack.add(AppRoute.HubDetail(hubId)) }
                            )
                            MainTab.Discover -> DiscoverScreen(
                                state = state,
                                viewModel = viewModel,
                                onOpenAbout = { backStack.add(AppRoute.About) },
                                onOpenConversation = { convoId ->
                                    activeTab = MainTab.Inbox
                                    backStack.clear()
                                    backStack.add(AppRoute.ConversationDetail(convoId))
                                }
                            )
                            MainTab.Inbox -> InboxScreen(
                                state = state,
                                viewModel = viewModel,
                                onOpenAbout = { backStack.add(AppRoute.About) },
                                onOpenConversation = { convoId -> backStack.add(AppRoute.ConversationDetail(convoId)) }
                            )
                            MainTab.Me -> MeScreen(
                                state = state,
                                viewModel = viewModel,
                                viewedStudentId = null,
                                onBack = { activeTab = MainTab.Pulse },
                                onOpenAbout = { backStack.add(AppRoute.About) },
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
                                onOpenAbout = { backStack.add(AppRoute.About) },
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
