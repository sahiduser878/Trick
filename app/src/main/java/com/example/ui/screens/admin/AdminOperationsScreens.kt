package com.example.ui.screens.admin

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.SponsorAccount
import com.example.data.model.SupportTicket
import com.example.data.model.TaskItem
import com.example.data.model.TaskSubmission
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GoldGlassCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.ObsidianOutlinedButton
import com.example.ui.components.PointsBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.components.TaskKingConfirmDialog
import com.example.ui.components.formatDateOnly
import com.example.ui.components.formatTimestamp
import com.example.ui.components.statusToneFor
import com.example.ui.state.AdminViewModel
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
fun AdminSubmissionsSection(adminViewModel: AdminViewModel, isBusy: Boolean) {
    val submissionsState by adminViewModel.allSubmissions.collectAsStateWithLifecycle()
    var filter by remember { mutableStateOf("SUBMITTED") }
    var rejectingSub by remember { mutableStateOf<TaskSubmission?>(null) }
    var rejectReason by remember { mutableStateOf("") }

    if (rejectingSub != null) {
        AlertDialog(
            onDismissRequest = { rejectingSub = null },
            containerColor = ObsidianCard,
            title = { Text("Reject Submission", color = CrimsonError) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Provide a clear rejection reason for @${rejectingSub?.username}:", color = SilverText)
                    OutlinedTextField(
                        value = rejectReason,
                        onValueChange = { rejectReason = it.take(400) },
                        label = { Text("Rejection reason") },
                        minLines = 2,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CrimsonError, unfocusedBorderColor = ObsidianBorder, focusedTextColor = IvoryText, unfocusedTextColor = IvoryText)
                    )
                }
            },
            confirmButton = {
                GoldPrimaryButton(
                    text = "Confirm Reject",
                    enabled = rejectReason.trim().length >= 3 && !isBusy,
                    onClick = {
                        adminViewModel.rejectSubmission(rejectingSub!!, rejectReason)
                        rejectingSub = null
                        rejectReason = ""
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { rejectingSub = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Cancel", color = SilverText)
                }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(listOf("SUBMITTED", "APPROVED", "REJECTED", "ALL")) { st ->
                FilterChip(
                    selected = filter == st,
                    onClick = { filter = st },
                    label = { Text(st) },
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GoldContainer, selectedLabelColor = BrightGold)
                )
            }
        }

        val list = ((submissionsState as? UiState.Success)?.data ?: emptyList())
            .filter { filter == "ALL" || it.status == filter }

        if (list.isEmpty()) {
            Box(Modifier.padding(16.dp)) {
                EmptyStateView(Icons.Rounded.FactCheck, "No Submissions Here", "Pending user task submissions appear here for verification.")
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(list, key = { it.id }) { sub ->
                    GoldGlassCard(highlighted = sub.status == "SUBMITTED") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(text = sub.statusEnum.label, tone = statusToneFor(sub.status))
                            PointsBadge(points = sub.rewardPoints)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(sub.taskTitle, style = MaterialTheme.typography.titleMedium, color = IvoryText)
                        Text("User: @${sub.username} • Sponsor: ${sub.sponsorName}", style = MaterialTheme.typography.bodySmall, color = ChampagneGold)
                        Spacer(Modifier.height(6.dp))
                        Text("Proof: ${sub.proofText}", style = MaterialTheme.typography.bodyMedium, color = SilverText)
                        if (!sub.proofImageUri.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            AsyncImage(
                                model = sub.proofImageUri,
                                contentDescription = "Proof attachment",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }
                        if (!sub.rejectionReason.isNullOrBlank()) {
                            Text("Rejection: ${sub.rejectionReason}", style = MaterialTheme.typography.bodySmall, color = CrimsonError)
                        }
                        if (sub.status == "SUBMITTED" || sub.status == "UNDER_REVIEW") {
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ObsidianOutlinedButton(
                                    text = "Reject",
                                    icon = Icons.Rounded.Close,
                                    tint = CrimsonError,
                                    enabled = !isBusy,
                                    modifier = Modifier.weight(1f),
                                    onClick = { rejectingSub = sub }
                                )
                                GoldPrimaryButton(
                                    text = "Approve",
                                    icon = Icons.Rounded.CheckCircle,
                                    enabled = !isBusy,
                                    modifier = Modifier.weight(1f),
                                    onClick = { adminViewModel.approveSubmission(sub) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminTasksSection(adminViewModel: AdminViewModel, isBusy: Boolean) {
    val tasksState by adminViewModel.allTasks.collectAsStateWithLifecycle()
    val sponsorsState by adminViewModel.allSponsors.collectAsStateWithLifecycle()
    val tasks = (tasksState as? UiState.Success)?.data ?: emptyList()
    val sponsors = (sponsorsState as? UiState.Success)?.data ?: emptyList()

    var editingTask by remember { mutableStateOf<TaskItem?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var deletingTask by remember { mutableStateOf<TaskItem?>(null) }

    if (deletingTask != null) {
        TaskKingConfirmDialog(
            title = "Delete Task",
            body = "Delete '${deletingTask?.title}' permanently? Consider Pausing or Archiving instead if submissions exist.",
            confirmText = "Delete",
            destructive = true,
            onConfirm = {
                adminViewModel.deleteTask(deletingTask!!)
                deletingTask = null
            },
            onDismiss = { deletingTask = null }
        )
    }

    if (showCreateDialog || editingTask != null) {
        AdminTaskEditorDialog(
            existing = editingTask,
            sponsors = sponsors,
            isBusy = isBusy,
            onDismiss = {
                showCreateDialog = false
                editingTask = null
            },
            onSave = { title, desc, cat, type, inst, pts, sponsor, days, elig, minAge, reqProof, hint, status ->
                adminViewModel.saveTask(
                    existingTaskId = editingTask?.id,
                    title = title,
                    description = desc,
                    category = cat,
                    taskType = type,
                    instructions = inst,
                    rewardPoints = pts,
                    sponsor = sponsor,
                    deadlineDaysFromNow = days,
                    eligibilityNote = elig,
                    minAge = minAge,
                    requiresProof = reqProof,
                    proofHint = hint,
                    quizQuestion = editingTask?.quizQuestion,
                    quizOptions = editingTask?.quizOptions ?: emptyList(),
                    quizCorrectIndex = editingTask?.quizCorrectIndex ?: -1L,
                    status = status
                )
                showCreateDialog = false
                editingTask = null
            }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GoldPrimaryButton(
                text = "Create New Task",
                icon = Icons.Rounded.Add,
                enabled = sponsors.isNotEmpty() && !isBusy,
                modifier = Modifier.fillMaxWidth(),
                onClick = { showCreateDialog = true }
            )
            if (sponsors.isEmpty()) {
                Text(
                    "Create a Sponsor Account or initialize the starter catalog first before creating tasks.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SilverText,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }

        items(tasks, key = { it.id }) { task ->
            GoldGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(text = "${task.category} • ${task.status}", tone = statusToneFor(task.status))
                    PointsBadge(points = task.rewardPoints)
                }
                Spacer(Modifier.height(6.dp))
                Text(task.title, style = MaterialTheme.typography.titleMedium, color = IvoryText)
                Text("Sponsor: ${task.sponsorName} • Due ${formatDateOnly(task.deadlineAt)}", style = MaterialTheme.typography.bodySmall, color = SilverText)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ObsidianOutlinedButton(
                        text = "Edit",
                        icon = Icons.Rounded.Edit,
                        modifier = Modifier.weight(1f),
                        onClick = { editingTask = task }
                    )
                    ObsidianOutlinedButton(
                        text = if (task.status == "ACTIVE") "Pause" else "Activate",
                        icon = if (task.status == "ACTIVE") Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            adminViewModel.updateTaskStatus(task, if (task.status == "ACTIVE") "PAUSED" else "ACTIVE")
                        }
                    )
                    ObsidianOutlinedButton(
                        text = "Delete",
                        icon = Icons.Rounded.Delete,
                        tint = CrimsonError,
                        modifier = Modifier.weight(1f),
                        onClick = { deletingTask = task }
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminTaskEditorDialog(
    existing: TaskItem?,
    sponsors: List<SponsorAccount>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        title: String, desc: String, cat: String, type: String, inst: String,
        pts: Long, sponsor: SponsorAccount, days: Int, elig: String,
        minAge: Long, reqProof: Boolean, hint: String, status: String
    ) -> Unit
) {
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var desc by remember { mutableStateOf(existing?.description ?: "") }
    var cat by remember { mutableStateOf(existing?.category ?: "DAILY") }
    var type by remember { mutableStateOf(existing?.taskType ?: "SPONSORED") }
    var inst by remember { mutableStateOf(existing?.instructions ?: "") }
    var pts by remember { mutableStateOf((existing?.rewardPoints ?: 100L).toString()) }
    var selectedSponsor by remember { mutableStateOf(sponsors.firstOrNull { it.id == existing?.sponsorId } ?: sponsors.first()) }
    var days by remember { mutableStateOf("7") }
    var elig by remember { mutableStateOf(existing?.eligibilityNote ?: "Verified members") }
    var adultOnly by remember { mutableStateOf((existing?.minAge ?: 13L) >= 18L) }
    var reqProof by remember { mutableStateOf(existing?.requiresProof ?: true) }
    var hint by remember { mutableStateOf(existing?.proofHint ?: "Provide clear completion details") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianCard,
        title = { Text(if (existing == null) "Create Task" else "Edit Task", color = BrightGold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it.take(100) }, label = { Text("Title") })
                OutlinedTextField(value = desc, onValueChange = { desc = it.take(600) }, label = { Text("Description") }, minLines = 2)
                OutlinedTextField(value = inst, onValueChange = { inst = it.take(1200) }, label = { Text("Instructions") }, minLines = 2)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = pts, onValueChange = { pts = it.filter(Char::isDigit) }, label = { Text("Reward PTS") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = days, onValueChange = { days = it.filter(Char::isDigit) }, label = { Text("Days Valid") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("DAILY", "SPECIAL", "WEEKLY").forEach { c ->
                        FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    sponsors.take(3).forEach { sp ->
                        FilterChip(selected = selectedSponsor.id == sp.id, onClick = { selectedSponsor = sp }, label = { Text(sp.name.take(14)) })
                    }
                }
                OutlinedTextField(value = elig, onValueChange = { elig = it.take(200) }, label = { Text("Eligibility Note") })
                OutlinedTextField(value = hint, onValueChange = { hint = it.take(200) }, label = { Text("Submission Hint") })
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("18+ Age Only", color = IvoryText)
                    Switch(checked = adultOnly, onCheckedChange = { adultOnly = it }, colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBlack, checkedTrackColor = ChampagneGold))
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Require Proof", color = IvoryText)
                    Switch(checked = reqProof, onCheckedChange = { reqProof = it }, colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBlack, checkedTrackColor = ChampagneGold))
                }
            }
        },
        confirmButton = {
            GoldPrimaryButton(
                text = "Save",
                enabled = !isBusy && title.trim().length >= 3 && desc.trim().length >= 5 && inst.trim().length >= 5,
                onClick = {
                    onSave(
                        title, desc, cat, type, inst,
                        (pts.toLongOrNull() ?: 50L).coerceIn(1L, 100000L),
                        selectedSponsor,
                        (days.toIntOrNull() ?: 7).coerceIn(1, 365),
                        elig,
                        if (adultOnly) 18L else 13L,
                        reqProof,
                        hint,
                        existing?.status ?: "ACTIVE"
                    )
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel", color = SilverText)
            }
        }
    )
}

@Composable
fun AdminUsersSection(adminViewModel: AdminViewModel, isBusy: Boolean) {
    val usersState by adminViewModel.allUsers.collectAsStateWithLifecycle()
    val users = (usersState as? UiState.Success)?.data ?: emptyList()
    var query by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search username or email...") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = ObsidianBorder, focusedTextColor = IvoryText, unfocusedTextColor = IvoryText)
        )

        val filtered = users.filter {
            query.isBlank() || it.username.contains(query, ignoreCase = true) || it.email.contains(query, ignoreCase = true)
        }
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filtered, key = { it.userId }) { user ->
                GoldGlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("@${user.username}", style = MaterialTheme.typography.titleMedium, color = IvoryText)
                            Text(user.email, style = MaterialTheme.typography.bodySmall, color = SilverText)
                        }
                        StatusPill(text = user.accountStatus, tone = statusToneFor(user.accountStatus))
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Approved: ${user.approvedPoints} PTS • Completed: ${user.completedTasksCount} • Age: ${user.ageBracket} • Flags: ${user.suspiciousFlags}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ChampagneGold
                    )
                    Spacer(Modifier.height(8.dp))
                    ObsidianOutlinedButton(
                        text = if (user.suspended) "Restore Account" else "Suspend Account",
                        icon = if (user.suspended) Icons.Rounded.Restore else Icons.Rounded.Block,
                        tint = if (user.suspended) EmeraldSuccess else CrimsonError,
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { adminViewModel.toggleUserSuspension(user) }
                    )
                }
            }
        }
    }
}

@Composable
fun AdminRewardsSection(adminViewModel: AdminViewModel) {
    val ledgerState by adminViewModel.allLedger.collectAsStateWithLifecycle()
    val ledger = (ledgerState as? UiState.Success)?.data ?: emptyList()

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(title = "Global Reward Ledger", subtitle = "${ledger.size} recorded transactions")
        }
        items(ledger, key = { it.id }) { entry ->
            GoldGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(entry.transactionId, style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                    StatusPill(text = entry.statusEnum.label, tone = statusToneFor(entry.status))
                }
                Spacer(Modifier.height(4.dp))
                Text("${entry.taskTitle} (+${entry.amountPoints} PTS)", style = MaterialTheme.typography.titleMedium, color = IvoryText)
                Text("Member: @${entry.username} • Sponsor: ${entry.sponsorName}", style = MaterialTheme.typography.bodySmall, color = SilverText)
                Text(formatTimestamp(entry.createdAt), style = MaterialTheme.typography.bodySmall, color = SilverText)
            }
        }
    }
}

@Composable
fun AdminSponsorsSection(adminViewModel: AdminViewModel, isBusy: Boolean) {
    val sponsorsState by adminViewModel.allSponsors.collectAsStateWithLifecycle()
    val sponsors = (sponsorsState as? UiState.Success)?.data ?: emptyList()

    var name by remember { mutableStateOf("") }
    var org by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var budget by remember { mutableStateOf("50000") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GoldGlassCard(highlighted = true) {
                Text("Add Verified Sponsor", style = MaterialTheme.typography.titleLarge, color = BrightGold)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = name, onValueChange = { name = it.take(80) }, label = { Text("Sponsor Name") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = org, onValueChange = { org = it.take(100) }, label = { Text("Organization") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = desc, onValueChange = { desc = it.take(400) }, label = { Text("Funding Scope") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = budget, onValueChange = { budget = it.filter(Char::isDigit) }, label = { Text("Budget Pool (PTS)") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                GoldPrimaryButton(
                    text = "Create Sponsor Account",
                    icon = Icons.Rounded.Add,
                    enabled = !isBusy && name.trim().length >= 2 && org.trim().length >= 2,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        adminViewModel.createSponsor(name, org, desc, budget.toLongOrNull() ?: 10000L)
                        name = ""
                        org = ""
                        desc = ""
                    }
                )
            }
        }

        items(sponsors, key = { it.id }) { sponsor ->
            GoldGlassCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(sponsor.name, style = MaterialTheme.typography.titleMedium, color = IvoryText)
                    StatusPill(text = sponsor.status, tone = statusToneFor(sponsor.status))
                }
                Text(sponsor.organization, style = MaterialTheme.typography.bodySmall, color = SilverText)
                Text("Remaining: ${sponsor.remainingPoints} / ${sponsor.allocatedBudgetPoints} PTS (Spent: ${sponsor.spentPoints})", style = MaterialTheme.typography.bodySmall, color = BrightGold)
                Spacer(Modifier.height(8.dp))
                ObsidianOutlinedButton(
                    text = if (sponsor.status == "ACTIVE") "Pause Sponsor" else "Activate Sponsor",
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { adminViewModel.toggleSponsor(sponsor) }
                )
            }
        }
    }
}

@Composable
fun AdminAnnouncementsSection(adminViewModel: AdminViewModel, isBusy: Boolean) {
    val annState by adminViewModel.allAnnouncements.collectAsStateWithLifecycle()
    val announcements = (annState as? UiState.Success)?.data ?: emptyList()

    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf("INFO") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GoldGlassCard(highlighted = true) {
                Text("Publish Announcement", style = MaterialTheme.typography.titleLarge, color = BrightGold)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("INFO", "PROMO", "MAINTENANCE").forEach { p ->
                        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p) })
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it.take(120) }, label = { Text("Headline") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = body, onValueChange = { body = it.take(800) }, label = { Text("Announcement Body") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                GoldPrimaryButton(
                    text = "Publish Notice",
                    icon = Icons.Rounded.Send,
                    enabled = !isBusy && title.trim().length >= 3 && body.trim().length >= 5,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        adminViewModel.publishAnnouncement(title, body, priority)
                        title = ""
                        body = ""
                    }
                )
            }
        }

        items(announcements, key = { it.id }) { ann ->
            GoldGlassCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(ann.title, style = MaterialTheme.typography.titleMedium, color = IvoryText)
                    StatusPill(text = ann.priority, tone = statusToneFor(ann.priority))
                }
                Text(ann.body, style = MaterialTheme.typography.bodySmall, color = SilverText)
            }
        }
    }
}

@Composable
fun AdminSupportSection(adminViewModel: AdminViewModel, isBusy: Boolean) {
    val ticketsState by adminViewModel.allTickets.collectAsStateWithLifecycle()
    val tickets = (ticketsState as? UiState.Success)?.data ?: emptyList()

    var replyingTicket by remember { mutableStateOf<SupportTicket?>(null) }
    var replyText by remember { mutableStateOf("") }
    var resolveOnReply by remember { mutableStateOf(true) }

    if (replyingTicket != null) {
        AlertDialog(
            onDismissRequest = { replyingTicket = null },
            containerColor = ObsidianCard,
            title = { Text("Reply to Ticket", color = BrightGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(replyingTicket?.subject ?: "", style = MaterialTheme.typography.titleMedium, color = IvoryText)
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { replyText = it.take(1500) },
                        label = { Text("Admin Reply") },
                        minLines = 3
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Mark as Resolved", color = IvoryText)
                        Switch(checked = resolveOnReply, onCheckedChange = { resolveOnReply = it }, colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBlack, checkedTrackColor = ChampagneGold))
                    }
                }
            },
            confirmButton = {
                GoldPrimaryButton(
                    text = "Send Reply",
                    enabled = replyText.trim().length >= 3 && !isBusy,
                    onClick = {
                        adminViewModel.replyToTicket(
                            replyingTicket!!,
                            if (resolveOnReply) "RESOLVED" else "IN_PROGRESS",
                            replyText
                        )
                        replyingTicket = null
                        replyText = ""
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { replyingTicket = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Cancel", color = SilverText)
                }
            }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(tickets, key = { it.id }) { ticket ->
            GoldGlassCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("@${ticket.username} • ${ticket.categoryEnum.label}", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                    StatusPill(text = ticket.statusEnum.label, tone = statusToneFor(ticket.status))
                }
                Spacer(Modifier.height(4.dp))
                Text(ticket.subject, style = MaterialTheme.typography.titleMedium, color = IvoryText)
                Text(ticket.message, style = MaterialTheme.typography.bodySmall, color = SilverText)
                if (!ticket.adminReply.isNullOrBlank()) {
                    Text("Reply: ${ticket.adminReply}", style = MaterialTheme.typography.bodySmall, color = EmeraldSuccess)
                }
                Spacer(Modifier.height(8.dp))
                ObsidianOutlinedButton(
                    text = "Reply / Update Status",
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        replyText = ticket.adminReply ?: ""
                        replyingTicket = ticket
                    }
                )
            }
        }
    }
}
