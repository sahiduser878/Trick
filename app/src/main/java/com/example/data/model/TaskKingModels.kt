package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TaskCategory(val label: String) {
    DAILY("Daily"),
    SPECIAL("Special"),
    WEEKLY("Weekly");

    companion object {
        fun fromRaw(raw: String?): TaskCategory =
            entries.firstOrNull { it.name == raw } ?: DAILY
    }
}

enum class TaskType(val label: String) {
    CHECK_IN("Daily Check-In"),
    QUIZ("Daily Quiz"),
    EDUCATION("Educational"),
    SPONSORED("Sponsored"),
    FEEDBACK("Feedback"),
    REVIEW("Content Review"),
    COMMUNITY("Community"),
    MULTI_STEP("Multi-Step");

    companion object {
        fun fromRaw(raw: String?): TaskType =
            entries.firstOrNull { it.name == raw } ?: CHECK_IN
    }
}

enum class TaskStatus(val label: String) {
    ACTIVE("Active"),
    PAUSED("Paused"),
    ARCHIVED("Archived"),
    EXPIRED("Expired");

    companion object {
        fun fromRaw(raw: String?): TaskStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class SubmissionStatus(val label: String) {
    STARTED("Started"),
    SUBMITTED("Submitted"),
    UNDER_REVIEW("Under Review"),
    APPROVED("Approved"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String?): SubmissionStatus =
            entries.firstOrNull { it.name == raw } ?: STARTED
    }
}

enum class LedgerStatus(val label: String) {
    PENDING("Pending"),
    APPROVED("Approved"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String?): LedgerStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class NotificationType(val label: String) {
    NEW_TASK("New Task"),
    APPROVED("Approved"),
    REJECTED("Rejected"),
    REWARD("Reward"),
    ANNOUNCEMENT("Announcement"),
    SECURITY("Security");

    companion object {
        fun fromRaw(raw: String?): NotificationType =
            entries.firstOrNull { it.name == raw } ?: ANNOUNCEMENT
    }
}

enum class TicketCategory(val label: String) {
    TASK_ISSUE("Task Issue"),
    REWARD_LEDGER("Reward Ledger"),
    ACCOUNT("Account"),
    COMPLIANCE("Compliance"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String?): TicketCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class TicketStatus(val label: String) {
    OPEN("Open"),
    IN_PROGRESS("In Progress"),
    RESOLVED("Resolved");

    companion object {
        fun fromRaw(raw: String?): TicketStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val bio: String? = null,
    val ageBracket: String = "ADULT_18_PLUS",
    val guardianEmail: String? = null,
    val guardianConsent: Boolean = false,
    val emailVerified: Boolean = false,
    val accountStatus: String = "ACTIVE",
    val role: String = "MEMBER",
    val approvedPoints: Long = 0L,
    val pendingPoints: Long = 0L,
    val completedTasksCount: Long = 0L,
    val streakDays: Long = 0L,
    val badges: List<String> = emptyList(),
    val privacyPublicLeaderboard: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val termsAccepted: Boolean = false,
    val suspiciousFlags: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val adultEligible: Boolean
        get() = ageBracket == "ADULT_18_PLUS"
    val suspended: Boolean
        get() = accountStatus == "SUSPENDED"
}

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val photoUrl: String? = null,
    val tierBadge: String = "CHALLENGER",
    val approvedPoints: Long = 0L,
    val weeklyPoints: Long = 0L,
    val monthlyPoints: Long = 0L,
    val dailyPoints: Long = 0L,
    val completedTasksCount: Long = 0L,
    val visible: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SponsorAccount(
    @DocumentId val id: String = "",
    val name: String = "",
    val organization: String = "",
    val description: String = "",
    val allocatedBudgetPoints: Long = 0L,
    val spentPoints: Long = 0L,
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val remainingPoints: Long
        get() = (allocatedBudgetPoints - spentPoints).coerceAtLeast(0L)
}

@Keep
@IgnoreExtraProperties
data class TaskItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "DAILY",
    val taskType: String = "CHECK_IN",
    val instructions: String = "",
    val rewardPoints: Long = 0L,
    val sponsorId: String = "",
    val sponsorName: String = "",
    val deadlineAt: Timestamp? = null,
    val eligibilityNote: String = "",
    val minAge: Long = 13L,
    val requiresProof: Boolean = false,
    val proofHint: String = "",
    val quizQuestion: String? = null,
    val quizOptions: List<String> = emptyList(),
    val quizCorrectIndex: Long = -1L,
    val status: String = "ACTIVE",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: TaskCategory
        get() = TaskCategory.fromRaw(category)
    val typeEnum: TaskType
        get() = TaskType.fromRaw(taskType)
    val statusEnum: TaskStatus
        get() = TaskStatus.fromRaw(status)
    val expiredByTime: Boolean
        get() = deadlineAt != null && deadlineAt.toDate().time < System.currentTimeMillis()
}

@Keep
@IgnoreExtraProperties
data class TaskSubmission(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val taskId: String = "",
    val taskTitle: String = "",
    val taskCategory: String = "DAILY",
    val rewardPoints: Long = 0L,
    val sponsorId: String = "",
    val sponsorName: String = "",
    val status: String = "SUBMITTED",
    val proofText: String = "",
    val proofImageUri: String? = null,
    val quizSelectedIndex: Long = -1L,
    val rejectionReason: String? = null,
    val reviewedBy: String? = null,
    val transactionRef: String? = null,
    @ServerTimestamp val submittedAt: Timestamp? = null,
    @ServerTimestamp val reviewedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: SubmissionStatus
        get() = SubmissionStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class RewardLedgerEntry(
    @DocumentId val id: String = "",
    val transactionId: String = "",
    val userId: String = "",
    val username: String = "",
    val taskId: String = "",
    val taskTitle: String = "",
    val submissionId: String = "",
    val sponsorId: String = "",
    val sponsorName: String = "",
    val amountPoints: Long = 0L,
    val status: String = "PENDING",
    val note: String = "",
    val verifiedBy: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: LedgerStatus
        get() = LedgerStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = "ANNOUNCEMENT",
    val read: Boolean = false,
    val relatedId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val typeEnum: NotificationType
        get() = NotificationType.fromRaw(type)
}

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val priority: String = "INFO",
    val active: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val subject: String = "",
    val category: String = "OTHER",
    val message: String = "",
    val status: String = "OPEN",
    val adminReply: String? = null,
    val repliedBy: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: TicketCategory
        get() = TicketCategory.fromRaw(category)
    val statusEnum: TicketStatus
        get() = TicketStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class AdminUser(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = "MODERATOR",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val action: String = "",
    val targetCollection: String = "",
    val targetId: String = "",
    val details: String = "",
    val severity: String = "INFO",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlatformConfig(
    @DocumentId val id: String = "",
    val withdrawalEnabled: Boolean = false,
    val withdrawalComplianceReason: String = "Real-money withdrawals remain disabled pending legal, KYC identity, and payment-provider compliance approval.",
    val minWithdrawalPoints: Long = 1000L,
    val maxWithdrawalPoints: Long = 50000L,
    val withdrawalFeePercent: Double = 0.0,
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)
