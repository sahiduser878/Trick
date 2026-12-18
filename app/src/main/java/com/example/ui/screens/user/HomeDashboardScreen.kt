package com.example.ui.screens.user

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Announcement
import com.example.data.model.AppNotification
import com.example.data.model.TaskItem
import com.example.data.model.TaskSubmission
import com.example.data.model.UserProfile
import com.example.ui.components.ComplianceDisclaimerBanner
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorRetryCard
import com.example.ui.components.GoldGlassCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.PointsBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.ShimmerSkeletonCard
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.components.formatTimestamp
import com.example.ui.components.statusToneFor
import com.example.ui.state.UiState
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BrightGold
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldGlassRim
import com.example.ui.theme.IvoryText
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SapphireInfo
import com.example.ui.theme.SilverText

@Composable
fun HomeDashboardScreen(
    profile: UserProfile,
    tasksState: UiState<List<TaskItem>>,
    submissionsState: UiState<List<TaskSubmission>>,
    announcementsState: UiState<List<Announcement>>,
    notificationsState: UiState<List<AppNotification>>,
    isAdmin: Boolean,
    onOpenTaskDetail: (TaskItem) -> Unit,
    onNavigateExplore: () -> Unit,
    onNavigateMyTasks: () -> Unit,
    onNavigateRewards: () -> Unit,
    onNavigateLeaderboard: () -> Unit,
    onNavigateNotifications: () -> Unit,
    onNavigateSupport: () -> Unit,
    onNavigateProfile: () -> Unit,
    onOpenAdminPortal: () -> Unit
) {
    val tasks = (tasksState as? UiState.Success)?.data ?: emptyList()
    val submissions = (submissionsState as? UiState.Success)?.data ?: emptyList()
    val announcements = (announcementsState as? UiState.Success)?.data ?: emptyList()
    val notifications = (notificationsState as? UiState.Success)?.data ?: emptyList()

    val availableTasks = tasks.filter { it.status == "ACTIVE" && !it.expiredByTime }
    val pendingSubmissions = submissions.filter { it.status == "SUBMITTED" || it.status == "UNDER_REVIEW" }
    val dailyChallenges = availableTasks.filter { it.category == "DAILY" }
    val unreadNotifications = notifications.count { !it.read }

    val animAvailable by animateIntAsState(availableTasks.size, tween(500), label = "avail")
    val animCompleted by animateIntAsState(profile.completedTasksCount.toInt(), tween(500), label = "comp")
    val animPending by animateIntAsState(pendingSubmissions.size, tween(500), label = "pend")
    val animApprovedPts by animateIntAsState(profile.approvedPoints.toInt(), tween(650), label = "pts")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Welcome Header
        item {
            GoldGlassCard(
                highlighted = true,
                contentPadding = PaddingValues(0.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_vault),
                        contentDescription = null,
                        modifier = Modifier
                            .matchParentSize()
                            .alpha(0.32f),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(ObsidianBlack.copy(alpha = 0.85f), ObsidianBlack.copy(alpha = 0.5f))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(CircleShape)
                                        .background(GoldContainer)
                                        .border(1.5.dp, ChampagneGold, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (!profile.photoUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = profile.photoUrl,
                                            contentDescription = "Profile photo",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Text(
                                            text = profile.username.take(2).uppercase(),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = BrightGold
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "Welcome back,",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SilverText
                                    )
                                    Text(
                                        text = "@${profile.username}",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = IvoryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            IconButton(
                                onClick = onNavigateNotifications,
                                modifier = Modifier.testTag("home_notifications_button")
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (unreadNotifications > 0) {
                                            Badge(containerColor = ChampagneGold, contentColor = ObsidianBlack) {
                                                Text("$unreadNotifications")
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        Icons.Rounded.Notifications,
                                        contentDescription = "Notifications",
                                        tint = BrightGold
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text(
                                    "APPROVED CREDITS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChampagneGold
                                )
                                Text(
                                    text = "$animApprovedPts PTS",
                                    style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = BrightGold
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatusPill(text = "${profile.streakDays}D STREAK", tone = StatusTone.GOLD)
                                if (isAdmin) {
                                    StatusPill(text = "ADMIN", tone = StatusTone.INFO)
                                }
                            }
                        }

                        if (isAdmin) {
                            GoldPrimaryButton(
                                text = "Open Admin Command Panel",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("open_admin_portal_button"),
                                onClick = onOpenAdminPortal
                            )
                        }
                    }
                }
            }
        }

        // Animated 2x2 Stats Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardStatCard(
                        title = "Available Tasks",
                        value = "$animAvailable",
                        icon = Icons.Rounded.Explore,
                        accent = ChampagneGold,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateExplore
                    )
                    DashboardStatCard(
                        title = "Completed",
                        value = "$animCompleted",
                        icon = Icons.Rounded.CheckCircle,
                        accent = EmeraldSuccess,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateMyTasks
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardStatCard(
                        title = "Pending Review",
                        value = "$animPending",
                        icon = Icons.Rounded.HourglassTop,
                        accent = AmberWarning,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateMyTasks
                    )
                    DashboardStatCard(
                        title = "Approved Ledger",
                        value = "$animApprovedPts",
                        icon = Icons.Rounded.AccountBalanceWallet,
                        accent = SapphireInfo,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateRewards
                    )
                }
            }
        }

        // Quick Actions Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickActionPill("Explore", Icons.Rounded.TaskAlt, Modifier.weight(1f), onNavigateExplore)
                QuickActionPill("Ranks", Icons.Rounded.EmojiEvents, Modifier.weight(1f), onNavigateLeaderboard)
                QuickActionPill("Support", Icons.Rounded.SupportAgent, Modifier.weight(1f), onNavigateSupport)
                QuickActionPill("Profile", Icons.Rounded.LocalFireDepartment, Modifier.weight(1f), onNavigateProfile)
            }
        }

        // Latest Announcements
        item {
            SectionHeader(title = "Latest Announcements", subtitle = "Verified platform updates")
        }
        when (announcementsState) {
            is UiState.Loading -> item { ShimmerSkeletonCard() }
            is UiState.Error -> item { ErrorRetryCard(announcementsState.message) }
            is UiState.Success -> {
                if (announcements.isEmpty()) {
                    item {
                        GoldGlassCard {
                            Text("No active announcements right now.", style = MaterialTheme.typography.bodyMedium, color = SilverText)
                        }
                    }
                } else {
                    items(announcements.take(2), key = { it.id }) { ann ->
                        GoldGlassCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Campaign, contentDescription = null, tint = ChampagneGold)
                                    Text(ann.title, style = MaterialTheme.typography.titleMedium, color = IvoryText)
                                }
                                StatusPill(text = ann.priority, tone = statusToneFor(ann.priority))
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(ann.body, style = MaterialTheme.typography.bodyMedium, color = SilverText)
                        }
                    }
                }
            }
        }

        // Daily Challenges Spotlight
        item {
            SectionHeader(
                title = "Daily Challenges",
                subtitle = "Fresh sponsor & platform activities",
                actionText = "See All",
                onActionClick = onNavigateExplore
            )
        }
        when (tasksState) {
            is UiState.Loading -> item { ShimmerSkeletonCard() }
            is UiState.Error -> item { ErrorRetryCard(tasksState.message) }
            is UiState.Success -> {
                if (dailyChallenges.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Rounded.TaskAlt,
                            title = "No Daily Challenges Active",
                            subtitle = if (isAdmin) {
                                "Open the Admin Panel to create tasks or initialize the starter catalog."
                            } else {
                                "New daily challenges will appear here once published by admins."
                            },
                            actionLabel = if (isAdmin) "Open Admin Panel" else "Explore Tasks",
                            onAction = if (isAdmin) onOpenAdminPortal else onNavigateExplore
                        )
                    }
                } else {
                    items(dailyChallenges.take(3), key = { it.id }) { task ->
                        GoldGlassCard(onClick = { onOpenTaskDetail(task) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(task.title, style = MaterialTheme.typography.titleMedium, color = IvoryText)
                                    Text(
                                        "${task.typeEnum.label} • ${task.sponsorName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SilverText
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                PointsBadge(points = task.rewardPoints)
                            }
                        }
                    }
                }
            }
        }

        // Recent Activity History
        item {
            SectionHeader(
                title = "Recent Activity",
                subtitle = "Latest task submissions & verifications",
                actionText = "My Tasks",
                onActionClick = onNavigateMyTasks
            )
        }
        if (submissions.isEmpty()) {
            item {
                GoldGlassCard {
                    Text(
                        "No task activity yet. Start a daily challenge or browse Explore to build your verified track record.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SilverText
                    )
                }
            }
        } else {
            items(submissions.take(4), key = { it.id }) { sub ->
                GoldGlassCard(onClick = onNavigateMyTasks) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sub.taskTitle, style = MaterialTheme.typography.titleMedium, color = IvoryText)
                            Text(
                                formatTimestamp(sub.updatedAt ?: sub.createdAt),
                                style = MaterialTheme.typography.bodySmall,
                                color = SilverText
                            )
                        }
                        StatusPill(text = sub.statusEnum.label, tone = statusToneFor(sub.status))
                    }
                }
            }
        }

        item {
            ComplianceDisclaimerBanner()
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun DashboardStatCard(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GoldGlassCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = IvoryText
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(title, style = MaterialTheme.typography.bodySmall, color = SilverText, maxLines = 1)
    }
}

@Composable
private fun QuickActionPill(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GoldGlassCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 6.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = label, tint = ChampagneGold, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = IvoryText, maxLines = 1)
        }
    }
}
