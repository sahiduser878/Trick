package com.example.ui.screens.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AdminUser
import com.example.data.model.AuditLog
import com.example.data.model.PlatformConfig
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GoldGlassCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.ObsidianOutlinedButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.components.formatTimestamp
import com.example.ui.components.statusToneFor
import com.example.ui.state.AdminViewModel
import com.example.ui.state.UiState
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BrightGold
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.IvoryText
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SilverText

enum class AdminSection(val label: String) {
    DASHBOARD("Dashboard"),
    SUBMISSIONS("Reviews"),
    TASKS("Tasks"),
    USERS("Users"),
    REWARDS("Rewards"),
    SPONSORS("Sponsors"),
    ANNOUNCEMENTS("Notices"),
    SUPPORT("Tickets"),
    REPORTS("Reports"),
    LOGS("Security Logs"),
    SETTINGS("Settings")
}

@Composable
fun AdminPortalScreen(
    isAdmin: Boolean,
    userEmail: String?,
    currentUserId: String,
    adminViewModel: AdminViewModel?,
    onExitAdmin: () -> Unit
) {
    BackHandler { onExitAdmin() }

    if (!isAdmin || adminViewModel == null) {
        AdminAccessGateScreen(
            userEmail = userEmail,
            currentUserId = currentUserId,
            onBack = onExitAdmin
        )
        return
    }

    var currentSection by remember { mutableStateOf(AdminSection.DASHBOARD) }
    val snackbarHostState = remember { SnackbarHostState() }
    val toast by adminViewModel.adminToast.collectAsStateWithLifecycle()
    val isBusy by adminViewModel.isBusy.collectAsStateWithLifecycle()

    LaunchedEffect(toast) {
        toast?.let {
            snackbarHostState.showSnackbar(it)
            adminViewModel.clearToast()
        }
    }

    Scaffold(
        containerColor = ObsidianBlack,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianSurface)
                    .padding(top = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onExitAdmin, modifier = Modifier.testTag("admin_exit_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Exit Admin", tint = ChampagneGold)
                        }
                        Column {
                            Text("ADMIN COMMAND", style = MaterialTheme.typography.titleLarge, color = BrightGold)
                            Text(userEmail ?: currentUserId, style = MaterialTheme.typography.bodySmall, color = SilverText)
                        }
                    }
                    StatusPill(text = "ROLE VERIFIED", tone = StatusTone.SUCCESS)
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(AdminSection.entries) { sec ->
                        FilterChip(
                            selected = currentSection == sec,
                            onClick = { currentSection = sec },
                            label = { Text(sec.label) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldContainer,
                                selectedLabelColor = BrightGold,
                                containerColor = ObsidianCard,
                                labelColor = SilverText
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
                .padding(innerPadding)
        ) {
            when (currentSection) {
                AdminSection.DASHBOARD -> AdminDashboardSection(
                    adminViewModel = adminViewModel,
                    isBusy = isBusy,
                    onNavigateSection = { currentSection = it }
                )
                AdminSection.SUBMISSIONS -> AdminSubmissionsSection(adminViewModel, isBusy)
                AdminSection.TASKS -> AdminTasksSection(adminViewModel, isBusy)
                AdminSection.USERS -> AdminUsersSection(adminViewModel, isBusy)
                AdminSection.REWARDS -> AdminRewardsSection(adminViewModel)
                AdminSection.SPONSORS -> AdminSponsorsSection(adminViewModel, isBusy)
                AdminSection.ANNOUNCEMENTS -> AdminAnnouncementsSection(adminViewModel, isBusy)
                AdminSection.SUPPORT -> AdminSupportSection(adminViewModel, isBusy)
                AdminSection.REPORTS -> AdminReportsSection(adminViewModel)
                AdminSection.LOGS -> AdminSecurityLogsSection(adminViewModel)
                AdminSection.SETTINGS -> AdminSettingsSection(adminViewModel, isBusy)
            }
        }
    }
}

@Composable
private fun AdminAccessGateScreen(
    userEmail: String?,
    currentUserId: String,
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        GoldGlassCard(
            highlighted = false,
            modifier = Modifier.widthIn(max = 500.dp),
            contentPadding = PaddingValues(24.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(48.dp))
                StatusPill(text = "ADMIN AUTHORIZATION REQUIRED", tone = StatusTone.WARNING)
                Text("Restricted Admin Portal", style = MaterialTheme.typography.headlineSmall, color = IvoryText)
                Text(
                    "Admin access is enforced server-side via Firestore Security Rules and the admin_users registry. Your signed-in account (${userEmail ?: currentUserId}) does not currently hold an active admin role.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SilverText
                )
                Text(
                    "UID: $currentUserId",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampagneGold
                )
                Spacer(Modifier.height(6.dp))
                ObsidianOutlinedButton(
                    text = "Return to User App",
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onBack
                )
            }
        }
    }
}

@Composable
private fun AdminDashboardSection(
    adminViewModel: AdminViewModel,
    isBusy: Boolean,
    onNavigateSection: (AdminSection) -> Unit
) {
    val usersState by adminViewModel.allUsers.collectAsStateWithLifecycle()
    val tasksState by adminViewModel.allTasks.collectAsStateWithLifecycle()
    val submissionsState by adminViewModel.allSubmissions.collectAsStateWithLifecycle()
    val ledgerState by adminViewModel.allLedger.collectAsStateWithLifecycle()
    val sponsorsState by adminViewModel.allSponsors.collectAsStateWithLifecycle()
    val ticketsState by adminViewModel.allTickets.collectAsStateWithLifecycle()

    val users = (usersState as? UiState.Success)?.data ?: emptyList()
    val tasks = (tasksState as? UiState.Success)?.data ?: emptyList()
    val submissions = (submissionsState as? UiState.Success)?.data ?: emptyList()
    val ledger = (ledgerState as? UiState.Success)?.data ?: emptyList()
    val sponsors = (sponsorsState as? UiState.Success)?.data ?: emptyList()
    val tickets = (ticketsState as? UiState.Success)?.data ?: emptyList()

    val activeUsers = users.count { it.accountStatus == "ACTIVE" }
    val pendingReviews = submissions.count { it.status == "SUBMITTED" || it.status == "UNDER_REVIEW" }
    val approvedSubs = submissions.count { it.status == "APPROVED" }
    val sponsorFunding = sponsors.sumOf { it.allocatedBudgetPoints }
    val rewardExpenditure = ledger.filter { it.status == "APPROVED" }.sumOf { it.amountPoints }
    val openTickets = tickets.count { it.status != "RESOLVED" }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (tasks.isEmpty() || sponsors.isEmpty()) {
            item {
                GoldGlassCard(highlighted = true) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = BrightGold)
                        Text("Starter Catalog Setup", style = MaterialTheme.typography.titleLarge, color = BrightGold)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Initialize legitimate sponsors, 6 Daily/Special/Weekly tasks, compliance config, and starter announcements in Firestore.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SilverText
                    )
                    Spacer(Modifier.height(10.dp))
                    GoldPrimaryButton(
                        text = if (isBusy) "Initializing..." else "Initialize Starter Catalog",
                        icon = Icons.Rounded.AutoAwesome,
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_seed_catalog_button"),
                        onClick = { adminViewModel.seedStarterCatalog() }
                    )
                }
            }
        }

        item {
            SectionHeader(title = "Platform Overview", subtitle = "Live Firestore metrics")
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdminMetricTile("Total Users", "${users.size}", "$activeUsers active", Icons.Rounded.Group, Modifier.weight(1f)) { onNavigateSection(AdminSection.USERS) }
                    AdminMetricTile("Pending Reviews", "$pendingReviews", "$approvedSubs approved", Icons.Rounded.FactCheck, Modifier.weight(1f)) { onNavigateSection(AdminSection.SUBMISSIONS) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdminMetricTile("Tasks Created", "${tasks.size}", "${tasks.count { it.status == "ACTIVE" }} active", Icons.Rounded.TaskAlt, Modifier.weight(1f)) { onNavigateSection(AdminSection.TASKS) }
                    AdminMetricTile("Open Tickets", "$openTickets", "${tickets.size} total", Icons.Rounded.SupportAgent, Modifier.weight(1f)) { onNavigateSection(AdminSection.SUPPORT) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdminMetricTile("Sponsor Budget", "$sponsorFunding", "PTS pooled", Icons.Rounded.AccountBalance, Modifier.weight(1f)) { onNavigateSection(AdminSection.SPONSORS) }
                    AdminMetricTile("Expenditure", "$rewardExpenditure", "PTS approved", Icons.Rounded.ReceiptLong, Modifier.weight(1f)) { onNavigateSection(AdminSection.REWARDS) }
                }
            }
        }

        item {
            SectionHeader(title = "Admin Modules", subtitle = "Quick jump to management consoles")
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ObsidianOutlinedButton(text = "Announcements", icon = Icons.Rounded.Campaign, modifier = Modifier.weight(1f), onClick = { onNavigateSection(AdminSection.ANNOUNCEMENTS) })
                    ObsidianOutlinedButton(text = "Reports", icon = Icons.Rounded.Analytics, modifier = Modifier.weight(1f), onClick = { onNavigateSection(AdminSection.REPORTS) })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ObsidianOutlinedButton(text = "Security Logs", icon = Icons.Rounded.Security, modifier = Modifier.weight(1f), onClick = { onNavigateSection(AdminSection.LOGS) })
                    ObsidianOutlinedButton(text = "Admin Settings", icon = Icons.Rounded.Settings, modifier = Modifier.weight(1f), onClick = { onNavigateSection(AdminSection.SETTINGS) })
                }
            }
        }
    }
}

@Composable
private fun AdminMetricTile(
    title: String,
    value: String,
    sub: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GoldGlassCard(modifier = modifier, onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(20.dp))
            Text(
                value,
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                color = BrightGold
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = IvoryText)
        Text(sub, style = MaterialTheme.typography.bodySmall, color = SilverText)
    }
}

@Composable
private fun AdminReportsSection(adminViewModel: AdminViewModel) {
    val submissionsState by adminViewModel.allSubmissions.collectAsStateWithLifecycle()
    val tasksState by adminViewModel.allTasks.collectAsStateWithLifecycle()
    val sponsorsState by adminViewModel.allSponsors.collectAsStateWithLifecycle()
    val usersState by adminViewModel.allUsers.collectAsStateWithLifecycle()

    val submissions = (submissionsState as? UiState.Success)?.data ?: emptyList()
    val tasks = (tasksState as? UiState.Success)?.data ?: emptyList()
    val sponsors = (sponsorsState as? UiState.Success)?.data ?: emptyList()
    val users = (usersState as? UiState.Success)?.data ?: emptyList()

    val approvedCount = submissions.count { it.status == "APPROVED" }
    val rejectedCount = submissions.count { it.status == "REJECTED" }
    val totalDecided = approvedCount + rejectedCount
    val approvalRate = if (totalDecided > 0) (approvedCount * 100) / totalDecided else 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionHeader(title = "Verification & Compliance Reports", subtitle = "Real-time integrity metrics")
        GoldGlassCard(highlighted = true) {
            Text("Submission Approval Rate: $approvalRate%", style = MaterialTheme.typography.titleLarge, color = BrightGold)
            Text("Approved: $approvedCount • Rejected: $rejectedCount • Total: ${submissions.size}", style = MaterialTheme.typography.bodyMedium, color = SilverText)
        }
        GoldGlassCard {
            Text("Category Distribution", style = MaterialTheme.typography.titleMedium, color = IvoryText)
            Spacer(Modifier.height(6.dp))
            Text("Daily Tasks: ${tasks.count { it.category == "DAILY" }}", style = MaterialTheme.typography.bodyMedium, color = SilverText)
            Text("Special Tasks: ${tasks.count { it.category == "SPECIAL" }}", style = MaterialTheme.typography.bodyMedium, color = SilverText)
            Text("Weekly Tasks: ${tasks.count { it.category == "WEEKLY" }}", style = MaterialTheme.typography.bodyMedium, color = SilverText)
        }
        GoldGlassCard {
            Text("Compliance Breakdown", style = MaterialTheme.typography.titleMedium, color = IvoryText)
            Spacer(Modifier.height(6.dp))
            Text("18+ Adult Accounts: ${users.count { it.adultEligible }}", style = MaterialTheme.typography.bodyMedium, color = EmeraldSuccess)
            Text("Under-18 Protected Accounts: ${users.count { !it.adultEligible }}", style = MaterialTheme.typography.bodyMedium, color = ChampagneGold)
            Text("Suspended Accounts: ${users.count { it.suspended }}", style = MaterialTheme.typography.bodyMedium, color = CrimsonError)
            Text("Active Sponsors: ${sponsors.count { it.status == "ACTIVE" }}", style = MaterialTheme.typography.bodyMedium, color = SilverText)
        }
    }
}

@Composable
private fun AdminSecurityLogsSection(adminViewModel: AdminViewModel) {
    val logsState by adminViewModel.auditLogs.collectAsStateWithLifecycle()
    var severityFilter by remember { mutableStateOf("ALL") }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(listOf("ALL", "INFO", "WARNING", "CRITICAL")) { sev ->
                FilterChip(
                    selected = severityFilter == sev,
                    onClick = { severityFilter = sev },
                    label = { Text(sev) },
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GoldContainer, selectedLabelColor = BrightGold)
                )
            }
        }

        val logs = ((logsState as? UiState.Success)?.data ?: emptyList())
            .filter { severityFilter == "ALL" || it.severity == severityFilter }

        if (logs.isEmpty()) {
            Box(Modifier.padding(16.dp)) {
                EmptyStateView(Icons.Rounded.Security, "No Security Logs", "Audit entries appear automatically on registrations and admin actions.")
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(logs, key = { it.id }) { log: AuditLog ->
                    GoldGlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(log.action, style = MaterialTheme.typography.titleMedium, color = IvoryText)
                            StatusPill(text = log.severity, tone = statusToneFor(log.severity))
                        }
                        Text(log.details, style = MaterialTheme.typography.bodySmall, color = SilverText)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Actor: ${log.actorEmail} • ${formatTimestamp(log.createdAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminSettingsSection(
    adminViewModel: AdminViewModel,
    isBusy: Boolean
) {
    val configState by adminViewModel.platformConfig.collectAsStateWithLifecycle()
    val adminsState by adminViewModel.adminUsers.collectAsStateWithLifecycle()
    val config = (configState as? UiState.Success)?.data ?: PlatformConfig()
    val admins = (adminsState as? UiState.Success)?.data ?: emptyList()

    var withdrawalEnabled by remember(config) { mutableStateOf(config.withdrawalEnabled) }
    var complianceReason by remember(config) { mutableStateOf(config.withdrawalComplianceReason) }
    var minWithdrawal by remember(config) { mutableStateOf(config.minWithdrawalPoints.toString()) }
    var maxWithdrawal by remember(config) { mutableStateOf(config.maxWithdrawalPoints.toString()) }
    var maintenanceMode by remember(config) { mutableStateOf(config.maintenanceMode) }
    var maintenanceMsg by remember(config) { mutableStateOf(config.maintenanceMessage) }

    var newAdminUid by remember { mutableStateOf("") }
    var newAdminEmail by remember { mutableStateOf("") }
    var newAdminName by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        GoldGlassCard(highlighted = true) {
            Text("Withdrawal Compliance & Maintenance", style = MaterialTheme.typography.titleLarge, color = BrightGold)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Enable Withdrawal Module", style = MaterialTheme.typography.bodyLarge, color = IvoryText)
                Switch(
                    checked = withdrawalEnabled,
                    onCheckedChange = { withdrawalEnabled = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBlack, checkedTrackColor = ChampagneGold)
                )
            }
            OutlinedTextField(
                value = complianceReason,
                onValueChange = { complianceReason = it.take(500) },
                label = { Text("Compliance Status Notice") },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = ObsidianBorder, focusedTextColor = IvoryText, unfocusedTextColor = IvoryText)
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = minWithdrawal,
                    onValueChange = { minWithdrawal = it.filter(Char::isDigit) },
                    label = { Text("Min PTS") },
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = ObsidianBorder, focusedTextColor = IvoryText, unfocusedTextColor = IvoryText)
                )
                OutlinedTextField(
                    value = maxWithdrawal,
                    onValueChange = { maxWithdrawal = it.filter(Char::isDigit) },
                    label = { Text("Max PTS") },
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = ObsidianBorder, focusedTextColor = IvoryText, unfocusedTextColor = IvoryText)
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Maintenance Banner Mode", style = MaterialTheme.typography.bodyLarge, color = IvoryText)
                Switch(
                    checked = maintenanceMode,
                    onCheckedChange = { maintenanceMode = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBlack, checkedTrackColor = AmberWarning)
                )
            }
            if (maintenanceMode) {
                OutlinedTextField(
                    value = maintenanceMsg,
                    onValueChange = { maintenanceMsg = it.take(300) },
                    label = { Text("Maintenance Banner Text") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = ObsidianBorder, focusedTextColor = IvoryText, unfocusedTextColor = IvoryText)
                )
            }
            Spacer(Modifier.height(10.dp))
            GoldPrimaryButton(
                text = if (isBusy) "Saving..." else "Save Platform Config",
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val minVal = minWithdrawal.toLongOrNull() ?: 1000L
                    val maxVal = (maxWithdrawal.toLongOrNull() ?: 50000L).coerceAtLeast(minVal)
                    adminViewModel.updatePlatformConfig(
                        config.copy(
                            withdrawalEnabled = withdrawalEnabled,
                            withdrawalComplianceReason = complianceReason,
                            minWithdrawalPoints = minVal,
                            maxWithdrawalPoints = maxVal,
                            maintenanceMode = maintenanceMode,
                            maintenanceMessage = maintenanceMsg
                        )
                    )
                }
            )
        }

        GoldGlassCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = ChampagneGold)
                Text("Admin Role Registry", style = MaterialTheme.typography.titleLarge, color = BrightGold)
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = newAdminUid,
                onValueChange = { newAdminUid = it.take(128) },
                label = { Text("User Firebase UID") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = ObsidianBorder, focusedTextColor = IvoryText, unfocusedTextColor = IvoryText)
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = newAdminEmail,
                onValueChange = { newAdminEmail = it.take(120) },
                label = { Text("Admin Email") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = ObsidianBorder, focusedTextColor = IvoryText, unfocusedTextColor = IvoryText)
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = newAdminName,
                onValueChange = { newAdminName = it.take(80) },
                label = { Text("Display Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = ObsidianBorder, focusedTextColor = IvoryText, unfocusedTextColor = IvoryText)
            )
            Spacer(Modifier.height(10.dp))
            GoldPrimaryButton(
                text = "Grant Moderator Role",
                enabled = !isBusy && newAdminUid.isNotBlank() && newAdminEmail.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    adminViewModel.upsertAdminUser(
                        uid = newAdminUid,
                        email = newAdminEmail,
                        name = newAdminName.ifBlank { "Moderator" },
                        role = "MODERATOR",
                        active = true
                    )
                    newAdminUid = ""
                    newAdminEmail = ""
                    newAdminName = ""
                }
            )
            Spacer(Modifier.height(10.dp))
            admins.forEach { adm: AdminUser ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(adm.displayName, style = MaterialTheme.typography.titleMedium, color = IvoryText)
                        Text("${adm.email} • ${adm.role}", style = MaterialTheme.typography.bodySmall, color = SilverText)
                    }
                    ObsidianOutlinedButton(
                        text = if (adm.active) "Revoke" else "Activate",
                        tint = if (adm.active) CrimsonError else EmeraldSuccess,
                        onClick = { adminViewModel.upsertAdminUser(adm.uid, adm.email, adm.displayName, adm.role, !adm.active) }
                    )
                }
            }
        }
    }
}
