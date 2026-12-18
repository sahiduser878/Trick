package com.example.ui.screens.user

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GppGood
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.LeaderboardEntry
import com.example.data.model.PlatformConfig
import com.example.data.model.RewardLedgerEntry
import com.example.data.model.SponsorAccount
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorRetryCard
import com.example.ui.components.GoldGlassCard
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
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldGlassRim
import com.example.ui.theme.IvoryText
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.SilverText

@Composable
fun RewardsScreen(
    profile: UserProfile,
    ledgerState: UiState<List<RewardLedgerEntry>>,
    sponsorsState: UiState<List<SponsorAccount>>,
    platformConfigState: UiState<PlatformConfig>
) {
    var statusFilter by remember { mutableStateOf("ALL") }
    var selectedEntry by remember { mutableStateOf<RewardLedgerEntry?>(null) }

    val ledger = (ledgerState as? UiState.Success)?.data ?: emptyList()
    val sponsors = (sponsorsState as? UiState.Success)?.data ?: emptyList()
    val config = (platformConfigState as? UiState.Success)?.data ?: PlatformConfig()

    val approvedTotal = ledger.filter { it.status == "APPROVED" }.sumOf { it.amountPoints }
    val pendingTotal = ledger.filter { it.status == "PENDING" }.sumOf { it.amountPoints }
    val rejectedTotal = ledger.filter { it.status == "REJECTED" }.sumOf { it.amountPoints }

    if (selectedEntry != null) {
        val item = selectedEntry!!
        AlertDialog(
            onDismissRequest = { selectedEntry = null },
            containerColor = ObsidianCard,
            title = { Text("Transaction Details", color = BrightGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Transaction ID: ${item.transactionId}", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                    Text("Task: ${item.taskTitle}", style = MaterialTheme.typography.titleMedium, color = IvoryText)
                    Text("Sponsor: ${item.sponsorName}", style = MaterialTheme.typography.bodyMedium, color = SilverText)
                    Text("Amount: ${item.amountPoints} PTS", style = MaterialTheme.typography.bodyMedium, color = BrightGold)
                    Text("Status: ${item.statusEnum.label}", style = MaterialTheme.typography.bodyMedium, color = IvoryText)
                    Text("Note: ${item.note}", style = MaterialTheme.typography.bodySmall, color = SilverText)
                    if (!item.verifiedBy.isNullOrBlank()) {
                        Text("Verified by Admin: ${item.verifiedBy}", style = MaterialTheme.typography.labelSmall, color = SilverText)
                    }
                    Text("Recorded: ${formatTimestamp(item.createdAt)}", style = MaterialTheme.typography.bodySmall, color = SilverText)
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedEntry = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Close", color = ChampagneGold)
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Ledger Totals Header
        item {
            GoldGlassCard(highlighted = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("TRANSPARENT REWARD LEDGER", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                        Text(
                            "${profile.approvedPoints} PTS",
                            style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = BrightGold
                        )
                    }
                    Image(
                        painter = painterResource(id = R.drawable.img_rewards_emblem),
                        contentDescription = null,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LedgerMetricChip("Approved", "$approvedTotal", EmeraldSuccess, Modifier.weight(1f))
                    LedgerMetricChip("Pending", "$pendingTotal", AmberWarning, Modifier.weight(1f))
                    LedgerMetricChip("Rejected", "$rejectedTotal", CrimsonError, Modifier.weight(1f))
                }
            }
        }

        // Compliance-Gated Withdrawal Module
        item {
            val userWithdrawalReady = config.withdrawalEnabled && profile.adultEligible && !profile.suspended
            GoldGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = if (userWithdrawalReady) Icons.Rounded.AccountBalance else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (userWithdrawalReady) EmeraldSuccess else AmberWarning
                        )
                        Text("Withdrawal Module", style = MaterialTheme.typography.titleMedium, color = IvoryText)
                    }
                    StatusPill(
                        text = if (userWithdrawalReady) "ELIGIBLE" else "DISABLED",
                        tone = if (userWithdrawalReady) StatusTone.SUCCESS else StatusTone.WARNING
                    )
                }
                Spacer(Modifier.height(8.dp))
                if (!config.withdrawalEnabled) {
                    Text(
                        config.withdrawalComplianceReason,
                        style = MaterialTheme.typography.bodySmall,
                        color = SilverText
                    )
                    Spacer(Modifier.height(10.dp))
                    ComplianceChecklistRow("Legal & Regulatory Approval", false)
                    ComplianceChecklistRow("Payment Provider Integration", false)
                    ComplianceChecklistRow("Age 18+ Eligibility", profile.adultEligible)
                    ComplianceChecklistRow("Email Identity Verified", profile.emailVerified)
                } else if (!profile.adultEligible) {
                    Text(
                        "Restricted financial reward functionality is permanently locked for under-18 accounts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CrimsonError
                    )
                } else {
                    Text(
                        "Limits: ${config.minWithdrawalPoints} - ${config.maxWithdrawalPoints} PTS • Fee: ${config.withdrawalFeePercent}%",
                        style = MaterialTheme.typography.bodyMedium,
                        color = BrightGold
                    )
                    Text(
                        "No withdrawal requests submitted yet. Payout methods require verified bank/provider rails.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SilverText
                    )
                }
            }
        }

        // Sponsor Funding Transparency
        item {
            SectionHeader(title = "Sponsor Funding Pools", subtitle = "Auditable pools backing every task reward")
        }
        when (sponsorsState) {
            is UiState.Loading -> item { ShimmerSkeletonCard() }
            is UiState.Error -> item { ErrorRetryCard(sponsorsState.message) }
            is UiState.Success -> {
                if (sponsors.isEmpty()) {
                    item {
                        GoldGlassCard {
                            Text("No sponsor accounts registered yet.", style = MaterialTheme.typography.bodyMedium, color = SilverText)
                        }
                    }
                } else {
                    items(sponsors, key = { it.id }) { sponsor ->
                        val ratio = if (sponsor.allocatedBudgetPoints > 0) {
                            (sponsor.remainingPoints.toFloat() / sponsor.allocatedBudgetPoints.toFloat()).coerceIn(0f, 1f)
                        } else 0f
                        GoldGlassCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.Verified, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                                    Text(sponsor.name, style = MaterialTheme.typography.titleMedium, color = IvoryText)
                                }
                                StatusPill(text = sponsor.status, tone = statusToneFor(sponsor.status))
                            }
                            Text(sponsor.organization, style = MaterialTheme.typography.bodySmall, color = SilverText)
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = ChampagneGold,
                                trackColor = ObsidianBorder
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Remaining Pool: ${sponsor.remainingPoints} / ${sponsor.allocatedBudgetPoints} PTS",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrightGold
                            )
                        }
                    }
                }
            }
        }

        // Reward Ledger History
        item {
            SectionHeader(title = "Reward Ledger History", subtitle = "Tap any entry for full transaction record")
        }
        item {
            val filters = listOf("ALL" to "All", "APPROVED" to "Approved", "PENDING" to "Pending", "REJECTED" to "Rejected")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filters) { (key, label) ->
                    FilterChip(
                        selected = statusFilter == key,
                        onClick = { statusFilter = key },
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
        }

        when (ledgerState) {
            is UiState.Loading -> item { ShimmerSkeletonCard() }
            is UiState.Error -> item { ErrorRetryCard(ledgerState.message) }
            is UiState.Success -> {
                val filtered = ledger.filter { statusFilter == "ALL" || it.status == statusFilter }
                if (filtered.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Rounded.ReceiptLong,
                            title = "No Ledger Transactions",
                            subtitle = "Submit verified tasks to generate transparent TK-TX ledger records."
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { entry ->
                        GoldGlassCard(onClick = { selectedEntry = entry }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(entry.transactionId, style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                                StatusPill(text = entry.statusEnum.label, tone = statusToneFor(entry.status))
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.taskTitle, style = MaterialTheme.typography.titleMedium, color = IvoryText)
                                    Text(entry.sponsorName, style = MaterialTheme.typography.bodySmall, color = SilverText)
                                }
                                Text(
                                    "+${entry.amountPoints} PTS",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = BrightGold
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
private fun LedgerMetricChip(label: String, value: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = ObsidianBlack,
        border = BorderStroke(1.dp, ObsidianBorder)
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily), color = color)
            Text(label, style = MaterialTheme.typography.bodySmall, color = SilverText)
        }
    }
}

@Composable
private fun ComplianceChecklistRow(label: String, satisfied: Boolean) {
    Row(
        modifier = Modifier.padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = if (satisfied) Icons.Rounded.GppGood else Icons.Rounded.Lock,
            contentDescription = null,
            tint = if (satisfied) EmeraldSuccess else SilverText,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = "$label: ${if (satisfied) "Satisfied" else "Pending"}",
            style = MaterialTheme.typography.bodySmall,
            color = if (satisfied) EmeraldSuccess else SilverText
        )
    }
}

@Composable
fun LeaderboardScreen(
    currentUserId: String,
    leaderboardState: UiState<List<LeaderboardEntry>>
) {
    var selectedTab by remember { mutableStateOf("DAILY") }
    val tabs = listOf("DAILY" to "Daily", "WEEKLY" to "Weekly", "MONTHLY" to "Monthly", "ACHIEVEMENTS" to "Achievements")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(tabs) { (key, label) ->
                FilterChip(
                    selected = selectedTab == key,
                    onClick = { selectedTab = key },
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

        when (leaderboardState) {
            is UiState.Loading -> {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    repeat(3) { ShimmerSkeletonCard() }
                }
            }
            is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorRetryCard(leaderboardState.message) }
            is UiState.Success -> {
                val sorted = when (selectedTab) {
                    "DAILY" -> leaderboardState.data.sortedByDescending { it.dailyPoints }
                    "WEEKLY" -> leaderboardState.data.sortedByDescending { it.weeklyPoints }
                    "MONTHLY" -> leaderboardState.data.sortedByDescending { it.monthlyPoints }
                    else -> leaderboardState.data.sortedByDescending { it.completedTasksCount }
                }

                if (sorted.isEmpty()) {
                    Box(Modifier.padding(16.dp)) {
                        EmptyStateView(
                            icon = Icons.Rounded.EmojiEvents,
                            title = "No Verified Rankings Yet",
                            subtitle = "Rankings update automatically as member task submissions are verified."
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(sorted, key = { _, item -> item.userId }) { index, entry ->
                            val rank = index + 1
                            val isMe = entry.userId == currentUserId
                            val scoreValue = when (selectedTab) {
                                "DAILY" -> "${entry.dailyPoints} PTS"
                                "WEEKLY" -> "${entry.weeklyPoints} PTS"
                                "MONTHLY" -> "${entry.monthlyPoints} PTS"
                                else -> "${entry.completedTasksCount} TASKS"
                            }

                            GoldGlassCard(highlighted = rank <= 3 || isMe) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(if (rank <= 3) GoldContainer else ObsidianBlack)
                                            .border(1.dp, if (rank <= 3) BrightGold else ObsidianBorder, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "#$rank",
                                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = if (rank <= 3) BrightGold else SilverText
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = "@${entry.username}${if (isMe) " (You)" else ""}",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = IvoryText
                                            )
                                            Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                                        }
                                        Text("Tier: ${entry.tierBadge}", style = MaterialTheme.typography.bodySmall, color = SilverText)
                                    }
                                    Text(
                                        text = scoreValue,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = BrightGold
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
