package com.example.ui.screens.user

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HelpCenter
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AppNotification
import com.example.data.model.SupportTicket
import com.example.data.model.TicketCategory
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorRetryCard
import com.example.ui.components.GoldGlassCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.ObsidianOutlinedButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.ShimmerSkeletonCard
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.components.TaskKingConfirmDialog
import com.example.ui.components.formatDateOnly
import com.example.ui.components.formatTimestamp
import com.example.ui.components.statusToneFor
import com.example.ui.state.UiState
import com.example.ui.theme.BrightGold
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.SilverText

@Composable
fun NotificationsScreen(
    notificationsState: UiState<List<AppNotification>>,
    onMarkRead: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var unreadOnly by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = ChampagneGold)
                }
                Text("Notifications", style = MaterialTheme.typography.headlineSmall, color = IvoryText)
            }
            FilterChip(
                selected = unreadOnly,
                onClick = { unreadOnly = !unreadOnly },
                label = { Text("Unread Only") },
                modifier = Modifier
                    .padding(end = 8.dp)
                    .heightIn(min = 48.dp),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = GoldContainer,
                    selectedLabelColor = BrightGold
                )
            )
        }

        when (notificationsState) {
            is UiState.Loading -> Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(3) { ShimmerSkeletonCard() }
            }
            is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorRetryCard(notificationsState.message) }
            is UiState.Success -> {
                val itemsList = notificationsState.data.filter { !unreadOnly || !it.read }
                if (itemsList.isEmpty()) {
                    Box(Modifier.padding(16.dp)) {
                        EmptyStateView(
                            icon = Icons.Rounded.NotificationsNone,
                            title = "All Caught Up",
                            subtitle = "Task approvals, reward credits, announcements, and security alerts appear here."
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(itemsList, key = { it.id }) { notif ->
                            GoldGlassCard(
                                highlighted = !notif.read,
                                onClick = { if (!notif.read) onMarkRead(notif.id) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusPill(text = notif.typeEnum.label, tone = statusToneFor(notif.type))
                                    Text(
                                        if (notif.read) "Read" else "New • Tap to mark read",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (notif.read) SilverText else BrightGold
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(notif.title, style = MaterialTheme.typography.titleMedium, color = IvoryText)
                                Text(notif.body, style = MaterialTheme.typography.bodyMedium, color = SilverText)
                                Spacer(Modifier.height(4.dp))
                                Text(formatTimestamp(notif.createdAt), style = MaterialTheme.typography.bodySmall, color = SilverText)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    profile: UserProfile,
    isAdmin: Boolean,
    isMutating: Boolean,
    onUpdatePhotoAndBio: (bio: String, photoUrl: String?, publicLb: Boolean, notifs: Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenAdmin: () -> Unit,
    onSignOut: () -> Unit
) {
    var bio by remember(profile.bio) { mutableStateOf(profile.bio ?: "") }
    var photoUrl by remember(profile.photoUrl) { mutableStateOf(profile.photoUrl) }
    var confirmLogout by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                photoUrl = uri.toString()
                onUpdatePhotoAndBio(bio, uri.toString(), profile.privacyPublicLeaderboard, profile.notificationsEnabled)
            }
        }
    )

    if (confirmLogout) {
        TaskKingConfirmDialog(
            title = "Sign Out",
            body = "Sign out of your verified Task King session?",
            confirmText = "Sign Out",
            onConfirm = {
                confirmLogout = false
                onSignOut()
            },
            onDismiss = { confirmLogout = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        GoldGlassCard(highlighted = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(GoldContainer)
                        .border(2.dp, ChampagneGold, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (!photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = photoUrl,
                            contentDescription = "Profile photo",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Text(profile.username.take(2).uppercase(), style = MaterialTheme.typography.headlineSmall, color = BrightGold)
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("@${profile.username}", style = MaterialTheme.typography.headlineSmall, color = IvoryText)
                    Text(profile.email, style = MaterialTheme.typography.bodySmall, color = SilverText)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(
                            text = if (profile.emailVerified) "VERIFIED" else "UNVERIFIED",
                            tone = if (profile.emailVerified) StatusTone.SUCCESS else StatusTone.WARNING
                        )
                        StatusPill(text = profile.ageBracket.replace("_", " "), tone = StatusTone.GOLD)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            ObsidianOutlinedButton(
                text = "Update Profile Photo",
                icon = Icons.Rounded.PhotoCamera,
                modifier = Modifier.fillMaxWidth(),
                onClick = { avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
            )
            Spacer(Modifier.height(10.dp))
            Text("Member since ${formatDateOnly(profile.createdAt)} • ${profile.completedTasksCount} Completed Tasks", style = MaterialTheme.typography.bodySmall, color = SilverText)
        }

        GoldGlassCard {
            Text("Bio", style = MaterialTheme.typography.titleMedium, color = BrightGold)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it.take(240) },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ChampagneGold,
                    unfocusedBorderColor = ObsidianBorder,
                    focusedTextColor = IvoryText,
                    unfocusedTextColor = IvoryText
                )
            )
            Spacer(Modifier.height(10.dp))
            GoldPrimaryButton(
                text = if (isMutating) "Saving..." else "Save Profile Bio",
                enabled = !isMutating,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    onUpdatePhotoAndBio(bio, photoUrl, profile.privacyPublicLeaderboard, profile.notificationsEnabled)
                }
            )
        }

        GoldGlassCard {
            Text("Achievement Badges", style = MaterialTheme.typography.titleMedium, color = BrightGold)
            Spacer(Modifier.height(8.dp))
            if (profile.badges.isEmpty()) {
                Text("Complete verified tasks to unlock achievement badges.", style = MaterialTheme.typography.bodySmall, color = SilverText)
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    profile.badges.forEach { badge ->
                        StatusPill(text = badge.replace("_", " "), tone = StatusTone.GOLD)
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ObsidianOutlinedButton(
                text = "Settings",
                icon = Icons.Rounded.Settings,
                modifier = Modifier
                    .weight(1f)
                    .testTag("profile_settings_button"),
                onClick = onOpenSettings
            )
            ObsidianOutlinedButton(
                text = "Support",
                icon = Icons.Rounded.SupportAgent,
                modifier = Modifier
                    .weight(1f)
                    .testTag("profile_support_button"),
                onClick = onOpenSupport
            )
        }

        ObsidianOutlinedButton(
            text = if (isAdmin) "Admin Command Panel" else "Admin Verification Portal",
            icon = Icons.Rounded.AdminPanelSettings,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("profile_admin_button"),
            onClick = onOpenAdmin
        )

        ObsidianOutlinedButton(
            text = "Sign Out",
            icon = Icons.AutoMirrored.Rounded.Logout,
            tint = CrimsonError,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("profile_logout_button"),
            onClick = { confirmLogout = true }
        )
    }
}

@Composable
fun SettingsScreen(
    profile: UserProfile,
    compactCards: Boolean,
    isAdmin: Boolean,
    onToggleCompactCards: (Boolean) -> Unit,
    onSavePreferences: (publicLb: Boolean, notifs: Boolean) -> Unit,
    onReplayOnboarding: () -> Unit,
    onOpenAdminPortal: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var publicLeaderboard by remember(profile.privacyPublicLeaderboard) { mutableStateOf(profile.privacyPublicLeaderboard) }
    var notificationsEnabled by remember(profile.notificationsEnabled) { mutableStateOf(profile.notificationsEnabled) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = ChampagneGold)
            }
            Text("Account & Privacy Settings", style = MaterialTheme.typography.headlineSmall, color = IvoryText)
        }

        GoldGlassCard {
            Text("Privacy & Notifications", style = MaterialTheme.typography.titleMedium, color = BrightGold)
            Spacer(Modifier.height(10.dp))
            SettingSwitchRow(
                title = "Show my handle on verified leaderboard",
                subtitle = "Only username and verified points are displayed (never PII).",
                checked = publicLeaderboard,
                onCheckedChange = {
                    publicLeaderboard = it
                    onSavePreferences(it, notificationsEnabled)
                }
            )
            SettingSwitchRow(
                title = "Task & reward notifications",
                subtitle = "Receive approval, rejection, and announcement updates.",
                checked = notificationsEnabled,
                onCheckedChange = {
                    notificationsEnabled = it
                    onSavePreferences(publicLeaderboard, it)
                }
            )
            SettingSwitchRow(
                title = "Compact task cards",
                subtitle = "Higher density layout in Task Explore.",
                checked = compactCards,
                onCheckedChange = onToggleCompactCards
            )
        }

        GoldGlassCard {
            Text("Session & Compliance", style = MaterialTheme.typography.titleMedium, color = BrightGold)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(18.dp))
                Text("Google Identity Session Active (${profile.accountStatus})", style = MaterialTheme.typography.bodySmall, color = IvoryText)
            }
            Spacer(Modifier.height(10.dp))
            ObsidianOutlinedButton(
                text = "Replay Platform Onboarding",
                modifier = Modifier.fillMaxWidth(),
                onClick = onReplayOnboarding
            )
            Spacer(Modifier.height(8.dp))
            ObsidianOutlinedButton(
                text = if (isAdmin) "Open Admin Panel" else "Admin Access Portal",
                icon = Icons.Rounded.AdminPanelSettings,
                modifier = Modifier.fillMaxWidth(),
                onClick = onOpenAdminPortal
            )
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = IvoryText)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SilverText)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBlack, checkedTrackColor = ChampagneGold)
        )
    }
}

@Composable
fun SupportScreen(
    ticketsState: UiState<List<SupportTicket>>,
    isMutating: Boolean,
    onSubmitTicket: (subject: String, category: String, message: String, onDone: () -> Unit) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val faqs = remember {
        listOf(
            "Where do Task King rewards come from?" to "All rewards are transparently funded by verified sponsor pools or the official Task King Foundation pool. There are no deposits, bets, or wagers.",
            "Why is the Withdrawal Module disabled?" to "Real-money reward payouts remain disabled until legal, age (18+), KYC identity, and payment-provider compliance approvals are finalized.",
            "How long does task verification take?" to "Submissions enter manual or sponsor review and generate a unique TK-TX ledger reference. Approved credits update your balance atomically."
        )
    }

    var expandedFaq by remember { mutableStateOf<Int?>(0) }
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(TicketCategory.TASK_ISSUE) }
    var localError by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = ChampagneGold)
                }
                Text("Help Center & Support", style = MaterialTheme.typography.headlineSmall, color = IvoryText)
            }
        }

        item {
            SectionHeader(title = "Frequently Asked Questions", subtitle = "Compliance, proof review, and ledger help")
        }

        items(faqs.size) { index ->
            val (q, a) = faqs[index]
            val expanded = expandedFaq == index
            GoldGlassCard(onClick = { expandedFaq = if (expanded) null else index }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(q, style = MaterialTheme.typography.titleMedium, color = IvoryText, modifier = Modifier.weight(1f))
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = ChampagneGold
                    )
                }
                AnimatedVisibility(visible = expanded) {
                    Text(a, style = MaterialTheme.typography.bodyMedium, color = SilverText, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }

        item {
            GoldGlassCard(highlighted = true) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.HelpCenter, contentDescription = null, tint = ChampagneGold)
                    Text("Open Support Ticket", style = MaterialTheme.typography.titleLarge, color = BrightGold)
                }
                Spacer(Modifier.height(10.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(TicketCategory.TASK_ISSUE, TicketCategory.REWARD_LEDGER, TicketCategory.ACCOUNT).forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label, maxLines = 1) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldContainer,
                                selectedLabelColor = BrightGold
                            )
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it.take(120) },
                    label = { Text("Subject") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("support_subject_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ChampagneGold,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedTextColor = IvoryText,
                        unfocusedTextColor = IvoryText
                    )
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it.take(1500) },
                    label = { Text("Describe your issue") },
                    minLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("support_message_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ChampagneGold,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedTextColor = IvoryText,
                        unfocusedTextColor = IvoryText
                    )
                )
                if (localError != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(localError!!, style = MaterialTheme.typography.bodySmall, color = CrimsonError)
                }
                Spacer(Modifier.height(10.dp))
                GoldPrimaryButton(
                    text = if (isMutating) "Sending..." else "Submit Ticket",
                    icon = Icons.Rounded.Send,
                    enabled = !isMutating,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("support_submit_button"),
                    onClick = {
                        when {
                            subject.trim().length < 3 -> localError = "Enter a subject (at least 3 characters)."
                            message.trim().length < 5 -> localError = "Enter details (at least 5 characters)."
                            else -> {
                                localError = null
                                onSubmitTicket(subject, selectedCategory.name, message) {
                                    subject = ""
                                    message = ""
                                }
                            }
                        }
                    }
                )
            }
        }

        item {
            SectionHeader(title = "My Support Tickets", subtitle = "Status & official admin replies")
        }

        when (ticketsState) {
            is UiState.Loading -> item { ShimmerSkeletonCard() }
            is UiState.Error -> item { ErrorRetryCard(ticketsState.message) }
            is UiState.Success -> {
                if (ticketsState.data.isEmpty()) {
                    item {
                        GoldGlassCard {
                            Text("You have no support tickets yet.", style = MaterialTheme.typography.bodyMedium, color = SilverText)
                        }
                    }
                } else {
                    items(ticketsState.data, key = { it.id }) { ticket ->
                        GoldGlassCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(ticket.categoryEnum.label, style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                                StatusPill(text = ticket.statusEnum.label, tone = statusToneFor(ticket.status))
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(ticket.subject, style = MaterialTheme.typography.titleMedium, color = IvoryText)
                            Text(ticket.message, style = MaterialTheme.typography.bodySmall, color = SilverText)
                            if (!ticket.adminReply.isNullOrBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(GoldContainer.copy(alpha = 0.6f), MaterialTheme.shapes.small)
                                        .padding(10.dp)
                                ) {
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(16.dp))
                                            Text("Admin Reply", style = MaterialTheme.typography.labelMedium, color = BrightGold)
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(ticket.adminReply, style = MaterialTheme.typography.bodySmall, color = IvoryText)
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
