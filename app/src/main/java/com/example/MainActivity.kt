package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.PreferencesRepository
import com.example.data.model.PlatformConfig
import com.example.data.model.TaskItem
import com.example.data.model.UserProfile
import com.example.data.remote.AdminRepository
import com.example.data.remote.TaskKingRepository
import com.example.data.remote.authStateFlow
import com.example.data.remote.signOutUser
import com.example.ui.components.ErrorRetryCard
import com.example.ui.components.ObsidianOutlinedButton
import com.example.ui.components.ShimmerSkeletonCard
import com.example.ui.screens.admin.AdminPortalScreen
import com.example.ui.screens.auth.AuthScreen
import com.example.ui.screens.auth.OnboardingScreen
import com.example.ui.screens.auth.RegistrationScreen
import com.example.ui.screens.auth.SplashScreen
import com.example.ui.screens.auth.SuspendedAccountScreen
import com.example.ui.screens.user.HomeDashboardScreen
import com.example.ui.screens.user.LeaderboardScreen
import com.example.ui.screens.user.MyTasksScreen
import com.example.ui.screens.user.NotificationsScreen
import com.example.ui.screens.user.ProfileScreen
import com.example.ui.screens.user.RewardsScreen
import com.example.ui.screens.user.SettingsScreen
import com.example.ui.screens.user.SupportScreen
import com.example.ui.screens.user.TaskDetailAndSubmitScreen
import com.example.ui.screens.user.TaskExploreScreen
import com.example.ui.state.AdminViewModel
import com.example.ui.state.TaskKingViewModel
import com.example.ui.state.UiState
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BrightGold
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SilverText
import com.example.ui.theme.TaskKingTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            TaskKingTheme {
                TaskKingRoot()
            }
        }
    }
}

private enum class MainTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    EXPLORE("Explore", Icons.Rounded.Explore),
    MY_TASKS("My Tasks", Icons.Rounded.AssignmentTurnedIn),
    REWARDS("Rewards", Icons.Rounded.AccountBalanceWallet),
    PROFILE("Profile", Icons.Rounded.Person)
}

private enum class SecondaryRoute {
    NONE,
    TASK_DETAIL,
    LEADERBOARD,
    NOTIFICATIONS,
    SETTINGS,
    SUPPORT,
    ADMIN
}

@Composable
private fun TaskKingRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefsRepo = remember(context) { PreferencesRepository(context.applicationContext) }
    val onboardingDone by prefsRepo.onboardingCompleted.collectAsStateWithLifecycle(initialValue = true)
    val compactCards by prefsRepo.compactTaskCards.collectAsStateWithLifecycle(initialValue = false)

    var showSplash by rememberSaveable { mutableStateOf(true) }
    var forceOnboarding by rememberSaveable { mutableStateOf(false) }

    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    when {
        showSplash -> {
            SplashScreen(onFinished = { showSplash = false })
        }
        !onboardingDone || forceOnboarding -> {
            OnboardingScreen(
                onComplete = {
                    forceOnboarding = false
                    scope.launch { prefsRepo.setOnboardingCompleted(true) }
                }
            )
        }
        currentUser == null -> {
            AuthScreen(
                onAuthSuccess = { /* authStateFlow updates automatically */ },
                onReplayOnboarding = { forceOnboarding = true }
            )
        }
        else -> {
            val user = currentUser!!
            key(user.uid) {
                AuthenticatedAppContent(
                    uid = user.uid,
                    email = user.email ?: "",
                    emailVerified = user.isEmailVerified,
                    compactCards = compactCards,
                    onToggleCompactCards = { compact ->
                        scope.launch { prefsRepo.setCompactTaskCards(compact) }
                    },
                    onReplayOnboarding = { forceOnboarding = true }
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedAppContent(
    uid: String,
    email: String,
    emailVerified: Boolean,
    compactCards: Boolean,
    onToggleCompactCards: (Boolean) -> Unit,
    onReplayOnboarding: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: TaskKingViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                TaskKingViewModel(TaskKingRepository(db), uid, email, emailVerified)
            }
        }
    )

    val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    val performSignOut: () -> Unit = {
        signOutUser(credentialManager, scope)
    }

    when (val pState = profileState) {
        is UiState.Loading -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBlack)
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Spacer(Modifier.height(36.dp))
                repeat(3) { ShimmerSkeletonCard() }
            }
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBlack)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 480.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ErrorRetryCard(pState.message)
                    ObsidianOutlinedButton(
                        text = "Sign Out",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = performSignOut
                    )
                }
            }
        }
        is UiState.Success -> {
            val profile = pState.data
            if (profile == null) {
                RegistrationScreen(
                    email = email,
                    emailVerified = emailVerified,
                    isSubmitting = isMutating,
                    feedbackMessage = feedback,
                    onRegister = { username, ageBracket, guardianEmail, guardianConsent ->
                        viewModel.registerProfile(username, ageBracket, guardianEmail, guardianConsent)
                    },
                    onSignOut = performSignOut
                )
            } else {
                TaskKingMemberShell(
                    profile = profile,
                    userEmail = email,
                    isAdmin = isAdmin,
                    compactCards = compactCards,
                    viewModel = viewModel,
                    onToggleCompactCards = onToggleCompactCards,
                    onReplayOnboarding = onReplayOnboarding,
                    onSignOut = performSignOut
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskKingMemberShell(
    profile: UserProfile,
    userEmail: String,
    isAdmin: Boolean,
    compactCards: Boolean,
    viewModel: TaskKingViewModel,
    onToggleCompactCards: (Boolean) -> Unit,
    onReplayOnboarding: () -> Unit,
    onSignOut: () -> Unit
) {
    var activeTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var secondaryRoute by rememberSaveable { mutableStateOf(SecondaryRoute.NONE) }
    var selectedTaskId by rememberSaveable { mutableStateOf<String?>(null) }

    val tasksState by viewModel.tasks.collectAsStateWithLifecycle()
    val submissionsState by viewModel.submissions.collectAsStateWithLifecycle()
    val ledgerState by viewModel.rewardLedger.collectAsStateWithLifecycle()
    val sponsorsState by viewModel.sponsors.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboard.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notifications.collectAsStateWithLifecycle()
    val announcementsState by viewModel.announcements.collectAsStateWithLifecycle()
    val ticketsState by viewModel.supportTickets.collectAsStateWithLifecycle()
    val configState by viewModel.platformConfig.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    val tasksList = (tasksState as? UiState.Success)?.data ?: emptyList()
    val submissionsList = (submissionsState as? UiState.Success)?.data ?: emptyList()
    val notificationsList = (notificationsState as? UiState.Success)?.data ?: emptyList()
    val unreadNotifs = notificationsList.count { !it.read }
    val platformConfig = (configState as? UiState.Success)?.data ?: PlatformConfig()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback) {
        feedback?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearFeedback()
        }
    }

    if (profile.suspended && secondaryRoute != SecondaryRoute.SUPPORT) {
        SuspendedAccountScreen(
            username = profile.username,
            onOpenSupport = { secondaryRoute = SecondaryRoute.SUPPORT },
            onSignOut = onSignOut
        )
        return
    }

    if (secondaryRoute == SecondaryRoute.ADMIN) {
        val adminViewModel: AdminViewModel? = if (isAdmin) {
            viewModel(
                key = "admin_${profile.userId}",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                        AdminViewModel(AdminRepository(db), TaskKingRepository(db), profile.userId)
                    }
                }
            )
        } else null

        AdminPortalScreen(
            isAdmin = isAdmin,
            userEmail = userEmail,
            currentUserId = profile.userId,
            adminViewModel = adminViewModel,
            onExitAdmin = { secondaryRoute = SecondaryRoute.NONE }
        )
        return
    }

    val openTaskDetail: (TaskItem) -> Unit = { task ->
        selectedTaskId = task.id
        secondaryRoute = SecondaryRoute.TASK_DETAIL
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(ObsidianBlack)) {
        val useNavRail = maxWidth >= 700.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavRail && secondaryRoute == SecondaryRoute.NONE) {
                NavigationRail(
                    containerColor = ObsidianSurface,
                    contentColor = ChampagneGold,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Spacer(Modifier.height(16.dp))
                    MainTab.entries.forEach { tab ->
                        NavigationRailItem(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = BrightGold,
                                selectedTextColor = BrightGold,
                                indicatorColor = GoldContainer,
                                unselectedIconColor = SilverText,
                                unselectedTextColor = SilverText
                            )
                        )
                    }
                }
            }

            Scaffold(
                containerColor = ObsidianBlack,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.navigationBars,
                topBar = {
                    if (secondaryRoute == SecondaryRoute.NONE) {
                        Column {
                            TopAppBar(
                                title = {
                                    Text(
                                        text = when (activeTab) {
                                            MainTab.HOME -> "TASK KING"
                                            MainTab.EXPLORE -> "Explore Tasks"
                                            MainTab.MY_TASKS -> "My Tasks"
                                            MainTab.REWARDS -> "Rewards & Ledger"
                                            MainTab.PROFILE -> "Profile"
                                        },
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = BrightGold
                                    )
                                },
                                actions = {
                                    IconButton(
                                        onClick = { secondaryRoute = SecondaryRoute.LEADERBOARD },
                                        modifier = Modifier.testTag("topbar_leaderboard_button")
                                    ) {
                                        Icon(Icons.Rounded.EmojiEvents, contentDescription = "Leaderboard", tint = ChampagneGold)
                                    }
                                    IconButton(
                                        onClick = { secondaryRoute = SecondaryRoute.NOTIFICATIONS },
                                        modifier = Modifier.testTag("topbar_notifications_button")
                                    ) {
                                        BadgedBox(
                                            badge = {
                                                if (unreadNotifs > 0) {
                                                    Badge(containerColor = ChampagneGold, contentColor = ObsidianBlack) {
                                                        Text("$unreadNotifs")
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(Icons.Rounded.Notifications, contentDescription = "Notifications", tint = ChampagneGold)
                                        }
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = ObsidianSurface,
                                    titleContentColor = BrightGold
                                )
                            )
                            if (platformConfig.maintenanceMode && platformConfig.maintenanceMessage.isNotBlank()) {
                                Surface(color = AmberContainer, modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "Notice: ${platformConfig.maintenanceMessage}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AmberWarning,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                },
                bottomBar = {
                    if (!useNavRail && secondaryRoute == SecondaryRoute.NONE) {
                        NavigationBar(
                            containerColor = ObsidianSurface,
                            tonalElevation = 0.dp
                        ) {
                            MainTab.entries.forEach { tab ->
                                NavigationBarItem(
                                    selected = activeTab == tab,
                                    onClick = { activeTab = tab },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label, maxLines = 1) },
                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = BrightGold,
                                        selectedTextColor = BrightGold,
                                        indicatorColor = GoldContainer,
                                        unselectedIconColor = SilverText,
                                        unselectedTextColor = SilverText
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(modifier = Modifier.fillMaxSize().widthIn(max = 900.dp)) {
                        Crossfade(
                            targetState = Pair(activeTab, secondaryRoute),
                            label = "main_nav"
                        ) { (tab, route) ->
                            when (route) {
                                SecondaryRoute.TASK_DETAIL -> {
                                    val task = tasksList.firstOrNull { it.id == selectedTaskId }
                                    if (task != null) {
                                        TaskDetailAndSubmitScreen(
                                            task = task,
                                            profile = profile,
                                            existingSubmission = viewModel.submissionForTask(task, submissionsList),
                                            isMutating = isMutating,
                                            onStartTask = { viewModel.startTask(task, profile) },
                                            onSubmitProof = { text, uri, quizIdx ->
                                                viewModel.submitTaskProof(task, profile, text, uri, quizIdx) {
                                                    secondaryRoute = SecondaryRoute.NONE
                                                    activeTab = MainTab.MY_TASKS
                                                }
                                            },
                                            onBack = { secondaryRoute = SecondaryRoute.NONE }
                                        )
                                    } else {
                                        secondaryRoute = SecondaryRoute.NONE
                                    }
                                }
                                SecondaryRoute.LEADERBOARD -> {
                                    Column(Modifier.fillMaxSize()) {
                                        Surface(color = ObsidianSurface, modifier = Modifier.fillMaxWidth()) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text("Verified Leaderboard", style = MaterialTheme.typography.headlineSmall, color = BrightGold)
                                                ObsidianOutlinedButton("Back", onClick = { secondaryRoute = SecondaryRoute.NONE })
                                            }
                                        }
                                        LeaderboardScreen(
                                            currentUserId = profile.userId,
                                            leaderboardState = leaderboardState
                                        )
                                    }
                                }
                                SecondaryRoute.NOTIFICATIONS -> {
                                    NotificationsScreen(
                                        notificationsState = notificationsState,
                                        onMarkRead = { viewModel.markNotificationRead(it) },
                                        onBack = { secondaryRoute = SecondaryRoute.NONE }
                                    )
                                }
                                SecondaryRoute.SETTINGS -> {
                                    SettingsScreen(
                                        profile = profile,
                                        compactCards = compactCards,
                                        isAdmin = isAdmin,
                                        onToggleCompactCards = onToggleCompactCards,
                                        onSavePreferences = { pub, notifs ->
                                            viewModel.updateProfilePreferences(
                                                profile.bio ?: "",
                                                profile.photoUrl,
                                                pub,
                                                notifs
                                            )
                                        },
                                        onReplayOnboarding = onReplayOnboarding,
                                        onOpenAdminPortal = { secondaryRoute = SecondaryRoute.ADMIN },
                                        onBack = { secondaryRoute = SecondaryRoute.NONE }
                                    )
                                }
                                SecondaryRoute.SUPPORT -> {
                                    SupportScreen(
                                        ticketsState = ticketsState,
                                        isMutating = isMutating,
                                        onSubmitTicket = { sub, cat, msg, onDone ->
                                            viewModel.createSupportTicket(profile, sub, cat, msg, onDone)
                                        },
                                        onBack = { secondaryRoute = SecondaryRoute.NONE }
                                    )
                                }
                                SecondaryRoute.ADMIN -> Unit
                                SecondaryRoute.NONE -> {
                                    when (tab) {
                                        MainTab.HOME -> HomeDashboardScreen(
                                            profile = profile,
                                            tasksState = tasksState,
                                            submissionsState = submissionsState,
                                            announcementsState = announcementsState,
                                            notificationsState = notificationsState,
                                            isAdmin = isAdmin,
                                            onOpenTaskDetail = openTaskDetail,
                                            onNavigateExplore = { activeTab = MainTab.EXPLORE },
                                            onNavigateMyTasks = { activeTab = MainTab.MY_TASKS },
                                            onNavigateRewards = { activeTab = MainTab.REWARDS },
                                            onNavigateLeaderboard = { secondaryRoute = SecondaryRoute.LEADERBOARD },
                                            onNavigateNotifications = { secondaryRoute = SecondaryRoute.NOTIFICATIONS },
                                            onNavigateSupport = { secondaryRoute = SecondaryRoute.SUPPORT },
                                            onNavigateProfile = { activeTab = MainTab.PROFILE },
                                            onOpenAdminPortal = { secondaryRoute = SecondaryRoute.ADMIN }
                                        )
                                        MainTab.EXPLORE -> TaskExploreScreen(
                                            tasksState = tasksState,
                                            submissions = submissionsList,
                                            compactCards = compactCards,
                                            submissionLookup = { viewModel.submissionForTask(it, submissionsList) },
                                            onSelectTask = openTaskDetail
                                        )
                                        MainTab.MY_TASKS -> MyTasksScreen(
                                            submissionsState = submissionsState,
                                            tasks = tasksList,
                                            onOpenTask = openTaskDetail
                                        )
                                        MainTab.REWARDS -> RewardsScreen(
                                            profile = profile,
                                            ledgerState = ledgerState,
                                            sponsorsState = sponsorsState,
                                            platformConfigState = configState
                                        )
                                        MainTab.PROFILE -> ProfileScreen(
                                            profile = profile,
                                            isAdmin = isAdmin,
                                            isMutating = isMutating,
                                            onUpdatePhotoAndBio = { bio, photo, pub, notifs ->
                                                viewModel.updateProfilePreferences(bio, photo, pub, notifs)
                                            },
                                            onOpenSettings = { secondaryRoute = SecondaryRoute.SETTINGS },
                                            onOpenSupport = { secondaryRoute = SecondaryRoute.SUPPORT },
                                            onOpenAdmin = { secondaryRoute = SecondaryRoute.ADMIN },
                                            onSignOut = onSignOut
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
