package com.example.ui.screens.user

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.model.TaskCategory
import com.example.data.model.TaskItem
import com.example.data.model.TaskSubmission
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorRetryCard
import com.example.ui.components.GoldGlassCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.ObsidianOutlinedButton
import com.example.ui.components.PointsBadge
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
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldGlassRim
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.SilverText

@Composable
fun TaskExploreScreen(
    tasksState: UiState<List<TaskItem>>,
    submissions: List<TaskSubmission>,
    compactCards: Boolean,
    submissionLookup: (TaskItem) -> TaskSubmission?,
    onSelectTask: (TaskItem) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("ALL") }

    val categories = listOf("ALL" to "All", "DAILY" to "Daily", "SPECIAL" to "Special", "WEEKLY" to "Weekly")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search tasks, sponsors, or keywords...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ChampagneGold) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("explore_search_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ChampagneGold,
                    unfocusedBorderColor = ObsidianBorder,
                    focusedTextColor = IvoryText,
                    unfocusedTextColor = IvoryText,
                    focusedContainerColor = ObsidianCard,
                    unfocusedContainerColor = ObsidianCard
                )
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { (key, label) ->
                    FilterChip(
                        selected = selectedCategory == key,
                        onClick = { selectedCategory = key },
                        label = { Text(label) },
                        modifier = Modifier.heightIn(min = 48.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldContainer,
                            selectedLabelColor = BrightGold,
                            containerColor = ObsidianCard,
                            labelColor = SilverText
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedCategory == key,
                            borderColor = ObsidianBorder,
                            selectedBorderColor = ChampagneGold
                        )
                    )
                }
            }
        }

        when (tasksState) {
            is UiState.Loading -> {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    repeat(3) { ShimmerSkeletonCard() }
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.padding(16.dp)) {
                    ErrorRetryCard(tasksState.message)
                }
            }
            is UiState.Success -> {
                val filtered = tasksState.data.filter { task ->
                    task.status != "ARCHIVED" &&
                        (selectedCategory == "ALL" || task.category == selectedCategory) &&
                        (query.isBlank() ||
                            task.title.contains(query, ignoreCase = true) ||
                            task.description.contains(query, ignoreCase = true) ||
                            task.sponsorName.contains(query, ignoreCase = true))
                }

                if (filtered.isEmpty()) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        EmptyStateView(
                            icon = Icons.Rounded.TaskAlt,
                            title = "No Matching Tasks",
                            subtitle = "Try another category or check back when sponsors fund new activities."
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filtered, key = { it.id }) { task ->
                            val existingSub = submissionLookup(task)
                            val effectiveStatus = when {
                                existingSub != null -> existingSub.statusEnum.label
                                task.expiredByTime -> "Expired"
                                task.status != "ACTIVE" -> task.statusEnum.label
                                else -> "Available"
                            }
                            GoldGlassCard(
                                onClick = { onSelectTask(task) },
                                contentPadding = PaddingValues(if (compactCards) 12.dp else 16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StatusPill(text = TaskCategory.fromRaw(task.category).label, tone = StatusTone.GOLD)
                                        StatusPill(text = effectiveStatus, tone = statusToneFor(effectiveStatus))
                                    }
                                    PointsBadge(points = task.rewardPoints)
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(task.title, style = MaterialTheme.typography.titleLarge, color = IvoryText)
                                if (!compactCards) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(task.description, style = MaterialTheme.typography.bodyMedium, color = SilverText, maxLines = 2)
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Funded by ${task.sponsorName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ChampagneGold
                                    )
                                    Text(
                                        "Due ${formatDateOnly(task.deadlineAt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SilverText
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

@Composable
fun TaskDetailAndSubmitScreen(
    task: TaskItem,
    profile: UserProfile,
    existingSubmission: TaskSubmission?,
    isMutating: Boolean,
    onStartTask: () -> Unit,
    onSubmitProof: (proofText: String, proofImageUri: String?, quizSelectedIndex: Int) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var showSubmitForm by remember { mutableStateOf(existingSubmission?.status == "STARTED") }
    var proofText by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var quizIndex by remember { mutableIntStateOf(-1) }
    var confirmDialogVisible by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> selectedImageUri = uri }
    )

    val ageBlocked = task.minAge >= 18 && !profile.adultEligible
    val isAvailable = task.status == "ACTIVE" && !task.expiredByTime && !ageBlocked && !profile.suspended

    if (confirmDialogVisible) {
        TaskKingConfirmDialog(
            title = "Submit Task Proof",
            body = "Duplicate submissions are blocked. Once submitted, '${task.title}' enters manual verification by ${task.sponsorName} & Task King admins.",
            confirmText = "Submit Now",
            onConfirm = {
                confirmDialogVisible = false
                onSubmitProof(proofText, selectedImageUri?.toString(), quizIndex)
            },
            onDismiss = { confirmDialogVisible = false }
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
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("task_detail_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = ChampagneGold)
            }
            Text("Task Details", style = MaterialTheme.typography.headlineSmall, color = IvoryText)
        }

        GoldGlassCard(highlighted = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(text = task.categoryEnum.label, tone = StatusTone.GOLD)
                    StatusPill(text = task.typeEnum.label, tone = StatusTone.INFO)
                }
                PointsBadge(points = task.rewardPoints)
            }
            Spacer(Modifier.height(12.dp))
            Text(task.title, style = MaterialTheme.typography.headlineMedium, color = IvoryText)
            Spacer(Modifier.height(8.dp))
            Text(task.description, style = MaterialTheme.typography.bodyLarge, color = SilverText)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Verified, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                Text("Sponsor: ${task.sponsorName}", style = MaterialTheme.typography.bodyMedium, color = BrightGold)
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = SilverText, modifier = Modifier.size(18.dp))
                Text("Deadline: ${formatTimestamp(task.deadlineAt)}", style = MaterialTheme.typography.bodySmall, color = SilverText)
            }
        }

        GoldGlassCard {
            Text("Instructions & Requirements", style = MaterialTheme.typography.titleMedium, color = BrightGold)
            Spacer(Modifier.height(8.dp))
            Text(task.instructions, style = MaterialTheme.typography.bodyMedium, color = IvoryText)
            Spacer(Modifier.height(12.dp))
            Text("Eligibility: ${task.eligibilityNote} (Min age ${task.minAge}+)", style = MaterialTheme.typography.bodySmall, color = SilverText)
            Text(
                "Submission: ${if (task.requiresProof) "Proof required (${task.proofHint})" else task.proofHint}",
                style = MaterialTheme.typography.bodySmall,
                color = SilverText
            )
        }

        if (ageBlocked) {
            GoldGlassCard {
                Text(
                    "Age Restriction: This activity requires 18+ eligibility and is disabled for under-18 accounts.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CrimsonError
                )
            }
        }

        if (existingSubmission != null && existingSubmission.status != "STARTED") {
            GoldGlassCard(highlighted = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Submission Status", style = MaterialTheme.typography.titleMedium, color = IvoryText)
                    StatusPill(text = existingSubmission.statusEnum.label, tone = statusToneFor(existingSubmission.status))
                }
                Spacer(Modifier.height(8.dp))
                if (!existingSubmission.transactionRef.isNullOrBlank()) {
                    Text("Transaction Ref: ${existingSubmission.transactionRef}", style = MaterialTheme.typography.labelSmall, color = BrightGold)
                }
                Text("Proof: ${existingSubmission.proofText}", style = MaterialTheme.typography.bodyMedium, color = SilverText)
                if (!existingSubmission.rejectionReason.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text("Rejection Reason: ${existingSubmission.rejectionReason}", style = MaterialTheme.typography.bodyMedium, color = CrimsonError)
                }
            }
        } else if (isAvailable) {
            if (!showSubmitForm && existingSubmission == null) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ObsidianOutlinedButton(
                        text = "Start Task",
                        icon = Icons.Rounded.PlayArrow,
                        enabled = !isMutating,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onStartTask()
                            showSubmitForm = true
                        }
                    )
                    GoldPrimaryButton(
                        text = "Complete & Submit",
                        icon = Icons.Rounded.Send,
                        enabled = !isMutating,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_submit_form_button"),
                        onClick = { showSubmitForm = true }
                    )
                }
            } else {
                // Task Submission View
                GoldGlassCard(highlighted = true) {
                    Text("Submit Verification", style = MaterialTheme.typography.titleLarge, color = BrightGold)
                    Spacer(Modifier.height(10.dp))

                    if (task.quizOptions.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Quiz, contentDescription = null, tint = ChampagneGold)
                            Text(task.quizQuestion ?: "Select your answer:", style = MaterialTheme.typography.titleMedium, color = IvoryText)
                        }
                        Spacer(Modifier.height(8.dp))
                        task.quizOptions.forEachIndexed { idx, option ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clickable { quizIndex = idx },
                                shape = RoundedCornerShape(12.dp),
                                color = if (quizIndex == idx) GoldContainer else ObsidianBlack,
                                border = BorderStroke(1.dp, if (quizIndex == idx) ChampagneGold else ObsidianBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = quizIndex == idx,
                                        onClick = { quizIndex = idx },
                                        colors = RadioButtonDefaults.colors(selectedColor = ChampagneGold)
                                    )
                                    Text(option, style = MaterialTheme.typography.bodyMedium, color = IvoryText)
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }

                    OutlinedTextField(
                        value = proofText,
                        onValueChange = { proofText = it.take(1500) },
                        label = { Text(if (task.requiresProof) "Proof Details (Required)" else "Notes / Confirmation (Optional)") },
                        placeholder = { Text(task.proofHint) },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("task_proof_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ChampagneGold,
                            unfocusedBorderColor = ObsidianBorder,
                            focusedLabelColor = ChampagneGold,
                            unfocusedLabelColor = SilverText,
                            focusedTextColor = IvoryText,
                            unfocusedTextColor = IvoryText
                        )
                    )

                    Spacer(Modifier.height(12.dp))
                    ObsidianOutlinedButton(
                        text = if (selectedImageUri == null) "Attach Proof Photo (Photo Picker)" else "Change Attached Photo",
                        icon = Icons.Rounded.AddPhotoAlternate,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    )

                    if (selectedImageUri != null) {
                        Spacer(Modifier.height(10.dp))
                        AsyncImage(
                            model = selectedImageUri,
                            contentDescription = "Selected proof attachment",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, GoldGlassRim, RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    GoldPrimaryButton(
                        text = if (isMutating) "Submitting..." else "Submit for Verification",
                        icon = Icons.Rounded.CheckCircle,
                        enabled = !isMutating,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("submit_task_proof_button"),
                        onClick = { confirmDialogVisible = true }
                    )
                }
            }
        }
    }
}

@Composable
fun MyTasksScreen(
    submissionsState: UiState<List<TaskSubmission>>,
    tasks: List<TaskItem>,
    onOpenTask: (TaskItem) -> Unit
) {
    var selectedFilter by remember { mutableStateOf("ALL") }
    val filters = listOf(
        "ALL" to "All",
        "STARTED" to "Started",
        "SUBMITTED" to "Submitted",
        "UNDER_REVIEW" to "Reviewing",
        "APPROVED" to "Approved",
        "REJECTED" to "Rejected"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filters) { (key, label) ->
                FilterChip(
                    selected = selectedFilter == key,
                    onClick = { selectedFilter = key },
                    label = { Text(label) },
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

        when (submissionsState) {
            is UiState.Loading -> {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    repeat(3) { ShimmerSkeletonCard() }
                }
            }
            is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorRetryCard(submissionsState.message) }
            is UiState.Success -> {
                val list = submissionsState.data.filter { selectedFilter == "ALL" || it.status == selectedFilter }
                if (list.isEmpty()) {
                    Box(Modifier.padding(16.dp)) {
                        EmptyStateView(
                            icon = Icons.Rounded.Shield,
                            title = "No Tasks in This Filter",
                            subtitle = "Tasks you start or submit will track here through verification and approval."
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(list, key = { it.id }) { sub ->
                            val matchingTask = tasks.firstOrNull { it.id == sub.taskId }
                            GoldGlassCard(onClick = { if (matchingTask != null) onOpenTask(matchingTask) }) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusPill(text = sub.statusEnum.label, tone = statusToneFor(sub.status))
                                    PointsBadge(points = sub.rewardPoints)
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(sub.taskTitle, style = MaterialTheme.typography.titleMedium, color = IvoryText)
                                Text("Sponsor: ${sub.sponsorName}", style = MaterialTheme.typography.bodySmall, color = ChampagneGold)
                                if (!sub.transactionRef.isNullOrBlank()) {
                                    Text("Ref: ${sub.transactionRef}", style = MaterialTheme.typography.labelSmall, color = SilverText)
                                }
                                if (!sub.rejectionReason.isNullOrBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text("Reason: ${sub.rejectionReason}", style = MaterialTheme.typography.bodySmall, color = CrimsonError)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
