package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.AdminUser
import com.example.data.model.AuditLog
import com.example.data.model.PlatformConfig
import com.example.data.model.RewardLedgerEntry
import com.example.data.model.SponsorAccount
import com.example.data.model.SupportTicket
import com.example.data.model.TaskItem
import com.example.data.model.TaskSubmission
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date
import java.util.UUID

class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireAdminActor(): Pair<String, String> {
        val user = auth.currentUser ?: throw IllegalStateException("Admin must be signed in.")
        return user.uid to (user.email ?: "admin@taskking.app")
    }

    private fun <T> Flow<T>.handleAdminStream(op: OperationType, path: String, expectedUid: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    fun observeAllUsers(): Flow<List<UserProfile>> = flow {
        val (uid, _) = requireAdminActor()
        emitAll(
            db.collection("users").snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleAdminStream(OperationType.LIST, "users", uid)
        )
    }

    fun observeAllSubmissions(): Flow<List<TaskSubmission>> = flow {
        val (uid, _) = requireAdminActor()
        emitAll(
            db.collection("task_submissions").snapshots()
                .map { snap ->
                    snap.toObjects(TaskSubmission::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .handleAdminStream(OperationType.LIST, "task_submissions", uid)
        )
    }

    fun observeAllLedger(): Flow<List<RewardLedgerEntry>> = flow {
        val (uid, _) = requireAdminActor()
        emitAll(
            db.collection("reward_ledger").snapshots()
                .map { snap ->
                    snap.toObjects(RewardLedgerEntry::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleAdminStream(OperationType.LIST, "reward_ledger", uid)
        )
    }

    fun observeAllSupportTickets(): Flow<List<SupportTicket>> = flow {
        val (uid, _) = requireAdminActor()
        emitAll(
            db.collection("support_tickets").snapshots()
                .map { snap ->
                    snap.toObjects(SupportTicket::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .handleAdminStream(OperationType.LIST, "support_tickets", uid)
        )
    }

    fun observeAdminUsers(): Flow<List<AdminUser>> = flow {
        val (uid, _) = requireAdminActor()
        emitAll(
            db.collection("admin_users").snapshots()
                .map { snap ->
                    snap.toObjects(AdminUser::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleAdminStream(OperationType.LIST, "admin_users", uid)
        )
    }

    fun observeAuditLogs(): Flow<List<AuditLog>> = flow {
        val (uid, _) = requireAdminActor()
        emitAll(
            db.collection("audit_logs").snapshots()
                .map { snap ->
                    snap.toObjects(AuditLog::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleAdminStream(OperationType.LIST, "audit_logs", uid)
        )
    }

    suspend fun saveTask(
        existingTaskId: String?,
        title: String,
        description: String,
        category: String,
        taskType: String,
        instructions: String,
        rewardPoints: Long,
        sponsor: SponsorAccount,
        deadlineDaysFromNow: Int,
        eligibilityNote: String,
        minAge: Long,
        requiresProof: Boolean,
        proofHint: String,
        quizQuestion: String?,
        quizOptions: List<String>,
        quizCorrectIndex: Long,
        status: String
    ): Result<String> {
        val taskId = existingTaskId ?: "task_${UUID.randomUUID().toString().take(8)}"
        val path = "tasks/$taskId"
        return try {
            val (adminUid, adminEmail) = requireAdminActor()
            require(title.trim().length in 3..100) { "Title must be 3-100 characters." }
            require(description.trim().length in 5..600) { "Description must be 5-600 characters." }
            require(instructions.trim().length in 5..1200) { "Instructions must be 5-1200 characters." }
            require(rewardPoints in 1L..100000L) { "Reward points must be between 1 and 100,000." }

            val deadlineMs = System.currentTimeMillis() + deadlineDaysFromNow.coerceIn(1, 365) * 86_400_000L
            val deadlineTs = Timestamp(Date(deadlineMs))

            val docRef = db.collection("tasks").document(taskId)
            val cleanQuizQuestion = quizQuestion?.trim()?.takeIf { it.isNotEmpty() }?.take(300)
            if (existingTaskId == null) {
                val payload = mutableMapOf<String, Any?>(
                    "title" to title.trim(),
                    "description" to description.trim(),
                    "category" to category,
                    "taskType" to taskType,
                    "instructions" to instructions.trim(),
                    "rewardPoints" to rewardPoints,
                    "sponsorId" to sponsor.id,
                    "sponsorName" to sponsor.name,
                    "deadlineAt" to deadlineTs,
                    "eligibilityNote" to eligibilityNote.trim().take(200),
                    "minAge" to minAge.coerceIn(13L, 21L),
                    "requiresProof" to requiresProof,
                    "proofHint" to proofHint.trim().take(200),
                    "quizQuestion" to cleanQuizQuestion,
                    "quizOptions" to quizOptions.take(6),
                    "quizCorrectIndex" to quizCorrectIndex.coerceIn(-1L, 5L),
                    "status" to status,
                    "createdBy" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
                appendAuditLog(adminUid, adminEmail, "TASK_CREATED", "tasks", taskId, "Created task '${title.trim()}' ($rewardPoints pts)", "INFO")
            } else {
                val updates = mutableMapOf<String, Any?>(
                    "title" to title.trim(),
                    "description" to description.trim(),
                    "category" to category,
                    "taskType" to taskType,
                    "instructions" to instructions.trim(),
                    "rewardPoints" to rewardPoints,
                    "sponsorId" to sponsor.id,
                    "sponsorName" to sponsor.name,
                    "deadlineAt" to deadlineTs,
                    "eligibilityNote" to eligibilityNote.trim().take(200),
                    "minAge" to minAge.coerceIn(13L, 21L),
                    "requiresProof" to requiresProof,
                    "proofHint" to proofHint.trim().take(200),
                    "quizQuestion" to cleanQuizQuestion,
                    "quizOptions" to quizOptions.take(6),
                    "quizCorrectIndex" to quizCorrectIndex.coerceIn(-1L, 5L),
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.update(updates).await()
                appendAuditLog(adminUid, adminEmail, "TASK_UPDATED", "tasks", taskId, "Updated task '${title.trim()}' ($status)", "INFO")
            }
            Result.success(taskId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTaskStatus(task: TaskItem, newStatus: String): Result<Unit> {
        val path = "tasks/${task.id}"
        return try {
            val (adminUid, adminEmail) = requireAdminActor()
            db.collection("tasks").document(task.id)
                .update(mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            appendAuditLog(adminUid, adminEmail, "TASK_STATUS_CHANGED", "tasks", task.id, "Changed '${task.title}' to $newStatus", "INFO")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(task: TaskItem): Result<Unit> {
        val path = "tasks/${task.id}"
        return try {
            val (adminUid, adminEmail) = requireAdminActor()
            db.collection("tasks").document(task.id).delete().await()
            appendAuditLog(adminUid, adminEmail, "TASK_DELETED", "tasks", task.id, "Deleted task '${task.title}'", "WARNING")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun approveSubmission(submission: TaskSubmission): Result<Unit> {
        val path = "task_submissions/${submission.id}"
        return try {
            val (adminUid, adminEmail) = requireAdminActor()
            val subRef = db.collection("task_submissions").document(submission.id)
            val ledgerId = "tx_${submission.id}"
            val ledgerRef = db.collection("reward_ledger").document(ledgerId)
            val userRef = db.collection("users").document(submission.userId)
            val lbRef = db.collection("leaderboard").document(submission.userId)
            val sponsorRef = db.collection("sponsor_accounts").document(submission.sponsorId)

            db.runTransaction { tx ->
                val subSnap = tx.get(subRef)
                val currentStatus = subSnap.getString("status") ?: ""
                if (currentStatus == "APPROVED") {
                    throw IllegalStateException("Submission is already approved.")
                }

                val userSnap = tx.get(userRef)
                val lbSnap = tx.get(lbRef)
                val sponsorSnap = tx.get(sponsorRef)
                val ledgerSnap = tx.get(ledgerRef)

                val reward = submission.rewardPoints
                val currentApproved = userSnap.getLong("approvedPoints") ?: 0L
                val currentCompleted = userSnap.getLong("completedTasksCount") ?: 0L
                val currentStreak = userSnap.getLong("streakDays") ?: 0L
                val newApproved = currentApproved + reward
                val newCompleted = currentCompleted + 1L

                val newTier = when {
                    newApproved >= 2000L -> "KING"
                    newApproved >= 800L -> "ROYAL"
                    newApproved >= 250L -> "KNIGHT"
                    else -> "CHALLENGER"
                }

                tx.update(
                    subRef,
                    mapOf(
                        "status" to "APPROVED",
                        "reviewedBy" to adminUid,
                        "reviewedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (ledgerSnap.exists()) {
                    tx.update(
                        ledgerRef,
                        mapOf(
                            "status" to "APPROVED",
                            "verifiedBy" to adminUid,
                            "note" to "Verified & approved by admin",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    val txId = submission.transactionRef ?: "TK-TX-${submission.id.take(8).uppercase()}"
                    tx.set(
                        ledgerRef,
                        mapOf(
                            "transactionId" to txId,
                            "userId" to submission.userId,
                            "username" to submission.username,
                            "taskId" to submission.taskId,
                            "taskTitle" to submission.taskTitle,
                            "submissionId" to submission.id,
                            "sponsorId" to submission.sponsorId,
                            "sponsorName" to submission.sponsorName,
                            "amountPoints" to reward,
                            "status" to "APPROVED",
                            "note" to "Verified & approved by admin",
                            "verifiedBy" to adminUid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                if (userSnap.exists()) {
                    val existingBadges = (userSnap.get("badges") as? List<*>)
                        ?.mapNotNull { it as? String }
                        ?.toMutableSet() ?: mutableSetOf()
                    if (newCompleted >= 1L) existingBadges.add("FIRST_TASK")
                    if (newCompleted >= 5L) existingBadges.add("TASK_VETERAN")
                    if (newApproved >= 500L) existingBadges.add("GOLD_TIER")
                    tx.update(
                        userRef,
                        mapOf(
                            "approvedPoints" to newApproved,
                            "completedTasksCount" to newCompleted,
                            "streakDays" to (currentStreak + 1L),
                            "badges" to existingBadges.take(15),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                if (lbSnap.exists()) {
                    val lbWeekly = (lbSnap.getLong("weeklyPoints") ?: 0L) + reward
                    val lbMonthly = (lbSnap.getLong("monthlyPoints") ?: 0L) + reward
                    val lbDaily = (lbSnap.getLong("dailyPoints") ?: 0L) + reward
                    tx.update(
                        lbRef,
                        mapOf(
                            "approvedPoints" to newApproved,
                            "weeklyPoints" to lbWeekly,
                            "monthlyPoints" to lbMonthly,
                            "dailyPoints" to lbDaily,
                            "completedTasksCount" to newCompleted,
                            "tierBadge" to newTier,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                if (sponsorSnap.exists()) {
                    val currentSpent = sponsorSnap.getLong("spentPoints") ?: 0L
                    tx.update(
                        sponsorRef,
                        mapOf(
                            "spentPoints" to (currentSpent + reward),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()

            db.collection("notifications").document("appr_${submission.id}").set(
                mapOf(
                    "userId" to submission.userId,
                    "title" to "Task Approved: +${submission.rewardPoints} pts",
                    "body" to "Your submission for '${submission.taskTitle}' was verified and credited to your ledger.",
                    "type" to "APPROVED",
                    "read" to false,
                    "relatedId" to submission.id,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            appendAuditLog(
                adminUid,
                adminEmail,
                "SUBMISSION_APPROVED",
                "task_submissions",
                submission.id,
                "Approved '${submission.taskTitle}' for @${submission.username} (+${submission.rewardPoints} pts)",
                "INFO"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rejectSubmission(submission: TaskSubmission, reason: String): Result<Unit> {
        val path = "task_submissions/${submission.id}"
        return try {
            val (adminUid, adminEmail) = requireAdminActor()
            val cleanReason = reason.trim()
            require(cleanReason.length in 3..400) { "Rejection reason must be 3-400 characters." }

            val batch = db.batch()
            val subRef = db.collection("task_submissions").document(submission.id)
            batch.update(
                subRef,
                mapOf(
                    "status" to "REJECTED",
                    "rejectionReason" to cleanReason,
                    "reviewedBy" to adminUid,
                    "reviewedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val ledgerRef = db.collection("reward_ledger").document("tx_${submission.id}")
            val ledgerSnap = ledgerRef.get().await()
            if (ledgerSnap.exists()) {
                batch.update(
                    ledgerRef,
                    mapOf(
                        "status" to "REJECTED",
                        "verifiedBy" to adminUid,
                        "note" to "Rejected: $cleanReason",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val notifRef = db.collection("notifications").document("rej_${submission.id}")
            batch.set(
                notifRef,
                mapOf(
                    "userId" to submission.userId,
                    "title" to "Submission Rejected",
                    "body" to "Your submission for '${submission.taskTitle}' was rejected: $cleanReason",
                    "type" to "REJECTED",
                    "read" to false,
                    "relatedId" to submission.id,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
            appendAuditLog(
                adminUid,
                adminEmail,
                "SUBMISSION_REJECTED",
                "task_submissions",
                submission.id,
                "Rejected '${submission.taskTitle}' for @${submission.username}: $cleanReason",
                "WARNING"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleUserSuspension(user: UserProfile): Result<Unit> {
        val path = "users/${user.userId}"
        return try {
            val (adminUid, adminEmail) = requireAdminActor()
            val newStatus = if (user.accountStatus == "ACTIVE") "SUSPENDED" else "ACTIVE"
            val newFlags = if (newStatus == "SUSPENDED") user.suspiciousFlags + 1L else user.suspiciousFlags
            db.collection("users").document(user.userId)
                .update(
                    mapOf(
                        "accountStatus" to newStatus,
                        "suspiciousFlags" to newFlags,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            db.collection("notifications").document("acct_${user.userId}_${System.currentTimeMillis()}").set(
                mapOf(
                    "userId" to user.userId,
                    "title" to if (newStatus == "SUSPENDED") "Account Suspended" else "Account Restored",
                    "body" to if (newStatus == "SUSPENDED") {
                        "Your account was suspended by moderation. Contact Support for review."
                    } else {
                        "Your account status has been restored to ACTIVE."
                    },
                    "type" to "SECURITY",
                    "read" to false,
                    "relatedId" to user.userId,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            appendAuditLog(
                adminUid,
                adminEmail,
                if (newStatus == "SUSPENDED") "USER_SUSPENDED" else "USER_RESTORED",
                "users",
                user.userId,
                "Updated @${user.username} status to $newStatus",
                if (newStatus == "SUSPENDED") "CRITICAL" else "INFO"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createSponsor(name: String, organization: String, description: String, budgetPoints: Long): Result<String> {
        val sponsorId = "sp_${UUID.randomUUID().toString().take(8)}"
        val path = "sponsor_accounts/$sponsorId"
        return try {
            val (adminUid, adminEmail) = requireAdminActor()
            require(name.trim().length in 2..80)
            require(organization.trim().length in 2..100)
            require(budgetPoints >= 0L)
            db.collection("sponsor_accounts").document(sponsorId).set(
                mapOf(
                    "name" to name.trim(),
                    "organization" to organization.trim(),
                    "description" to description.trim().take(400),
                    "allocatedBudgetPoints" to budgetPoints,
                    "spentPoints" to 0L,
                    "status" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            appendAuditLog(adminUid, adminEmail, "SPONSOR_CREATED", "sponsor_accounts", sponsorId, "Added sponsor '${name.trim()}' ($budgetPoints pts)", "INFO")
            Result.success(sponsorId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleSponsorStatus(sponsor: SponsorAccount): Result<Unit> {
        val path = "sponsor_accounts/${sponsor.id}"
        return try {
            val (adminUid, adminEmail) = requireAdminActor()
            val next = if (sponsor.status == "ACTIVE") "PAUSED" else "ACTIVE"
            db.collection("sponsor_accounts").document(sponsor.id)
                .update(mapOf("status" to next, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            appendAuditLog(adminUid, adminEmail, "SPONSOR_TOGGLED", "sponsor_accounts", sponsor.id, "Set sponsor '${sponsor.name}' to $next", "INFO")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun publishAnnouncement(title: String, body: String, priority: String): Result<String> {
        val id = "ann_${UUID.randomUUID().toString().take(8)}"
        val path = "announcements/$id"
        return try {
            val (adminUid, adminEmail) = requireAdminActor()
            require(title.trim().length in 3..120)
            require(body.trim().length in 5..800)
            db.collection("announcements").document(id).set(
                mapOf(
                    "title" to title.trim(),
                    "body" to body.trim(),
                    "priority" to priority,
                    "active" to true,
                    "createdBy" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            appendAuditLog(adminUid, adminEmail, "ANNOUNCEMENT_PUBLISHED", "announcements", id, "Published '$title' ($priority)", "INFO")
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun replyToTicket(ticket: SupportTicket, newStatus: String, reply: String): Result<Unit> {
        val path = "support_tickets/${ticket.id}"
        return try {
            val (adminUid, adminEmail) = requireAdminActor()
            val cleanReply = reply.trim()
            require(cleanReply.length in 3..1500) { "Reply must be 3-1500 characters." }

            val batch = db.batch()
            batch.update(
                db.collection("support_tickets").document(ticket.id),
                mapOf(
                    "status" to newStatus,
                    "adminReply" to cleanReply,
                    "repliedBy" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("notifications").document("tkt_${ticket.id}_${System.currentTimeMillis()}"),
                mapOf(
                    "userId" to ticket.userId,
                    "title" to "Support Reply: ${ticket.subject.take(40)}",
                    "body" to cleanReply.take(240),
                    "type" to "ANNOUNCEMENT",
                    "read" to false,
                    "relatedId" to ticket.id,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            appendAuditLog(adminUid, adminEmail, "SUPPORT_TICKET_REPLIED", "support_tickets", ticket.id, "Replied to ticket ($newStatus)", "INFO")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePlatformConfig(config: PlatformConfig): Result<Unit> {
        val path = "platform_config/settings"
        return try {
            val (adminUid, adminEmail) = requireAdminActor()
            db.collection("platform_config").document("settings").set(
                mapOf(
                    "withdrawalEnabled" to config.withdrawalEnabled,
                    "withdrawalComplianceReason" to config.withdrawalComplianceReason.take(500),
                    "minWithdrawalPoints" to config.minWithdrawalPoints.coerceAtLeast(0L),
                    "maxWithdrawalPoints" to config.maxWithdrawalPoints.coerceAtLeast(config.minWithdrawalPoints),
                    "withdrawalFeePercent" to config.withdrawalFeePercent.coerceIn(0.0, 50.0),
                    "maintenanceMode" to config.maintenanceMode,
                    "maintenanceMessage" to config.maintenanceMessage.take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            appendAuditLog(adminUid, adminEmail, "PLATFORM_CONFIG_UPDATED", "platform_config", "settings", "WithdrawalEnabled=${config.withdrawalEnabled}, Maintenance=${config.maintenanceMode}", "WARNING")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertAdminUser(uid: String, email: String, displayName: String, role: String, active: Boolean): Result<Unit> {
        val cleanUid = uid.trim()
        val path = "admin_users/$cleanUid"
        return try {
            val (adminUid, adminEmail) = requireAdminActor()
            require(cleanUid.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) { "Invalid UID format." }
            db.collection("admin_users").document(cleanUid).set(
                mapOf(
                    "uid" to cleanUid,
                    "email" to email.trim().take(120),
                    "displayName" to displayName.trim().take(80),
                    "role" to role,
                    "active" to active,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            appendAuditLog(adminUid, adminEmail, "ADMIN_ROLE_UPDATED", "admin_users", cleanUid, "Role=$role Active=$active for $email", "CRITICAL")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun seedStarterCatalog(): Result<Unit> {
        val path = "tasks"
        return try {
            val (adminUid, adminEmail) = requireAdminActor()
            val batch = db.batch()
            val deadline7d = Timestamp(Date(System.currentTimeMillis() + 7L * 86_400_000L))
            val deadline3d = Timestamp(Date(System.currentTimeMillis() + 3L * 86_400_000L))

            batch.set(
                db.collection("platform_config").document("settings"),
                mapOf(
                    "withdrawalEnabled" to false,
                    "withdrawalComplianceReason" to "Real-money withdrawals remain disabled until legal, 18+ age verification, KYC identity, and payment-provider compliance checks are completed.",
                    "minWithdrawalPoints" to 1000L,
                    "maxWithdrawalPoints" to 50000L,
                    "withdrawalFeePercent" to 0.0,
                    "maintenanceMode" to false,
                    "maintenanceMessage" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            batch.set(
                db.collection("sponsor_accounts").document("sp_foundation"),
                mapOf(
                    "name" to "Task King Foundation",
                    "organization" to "Task King Community Pool",
                    "description" to "Official platform pool funding daily check-ins, educational quizzes, and community achievements.",
                    "allocatedBudgetPoints" to 250000L,
                    "spentPoints" to 0L,
                    "status" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            batch.set(
                db.collection("sponsor_accounts").document("sp_atlas_research"),
                mapOf(
                    "name" to "Atlas Research Guild",
                    "organization" to "Atlas UX & Product Insights",
                    "description" to "Verified sponsor funding product feedback, UX reviews, and knowledge challenges.",
                    "allocatedBudgetPoints" to 120000L,
                    "spentPoints" to 0L,
                    "status" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val starterTasks = listOf(
                "task_daily_checkin" to mapOf(
                    "title" to "Daily Royal Check-In",
                    "description" to "Verify your daily activity presence and maintain your challenger streak.",
                    "category" to "DAILY",
                    "taskType" to "CHECK_IN",
                    "instructions" to "Tap Start & Submit once per day to log your verified daily presence. No deposits or wagering required.",
                    "rewardPoints" to 25L,
                    "sponsorId" to "sp_foundation",
                    "sponsorName" to "Task King Foundation",
                    "deadlineAt" to deadline3d,
                    "eligibilityNote" to "All active accounts (13+)",
                    "minAge" to 13L,
                    "requiresProof" to false,
                    "proofHint" to "Instant confirmation log",
                    "quizOptions" to emptyList<String>(),
                    "quizCorrectIndex" to -1L,
                    "status" to "ACTIVE",
                    "createdBy" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                "task_daily_quiz" to mapOf(
                    "title" to "Daily Digital Literacy Quiz",
                    "description" to "Answer today's security & financial-literacy question to earn verified credits.",
                    "category" to "DAILY",
                    "taskType" to "QUIZ",
                    "instructions" to "Read the prompt carefully and select the accurate security practice below.",
                    "rewardPoints" to 60L,
                    "sponsorId" to "sp_foundation",
                    "sponsorName" to "Task King Foundation",
                    "deadlineAt" to deadline3d,
                    "eligibilityNote" to "All active accounts (13+)",
                    "minAge" to 13L,
                    "requiresProof" to false,
                    "proofHint" to "Select quiz answer",
                    "quizQuestion" to "Which practice best protects a rewards account from unauthorized access?",
                    "quizOptions" to listOf(
                        "Sharing your login session with friends",
                        "Using verified Google Sign-In and never sharing credentials",
                        "Creating multiple duplicate accounts",
                        "Skipping email verification"
                    ),
                    "quizCorrectIndex" to 1L,
                    "status" to "ACTIVE",
                    "createdBy" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                "task_edu_compliance" to mapOf(
                    "title" to "Transparent Rewards Education",
                    "description" to "Summarize how sponsor-funded rewards differ from chance-based schemes.",
                    "category" to "DAILY",
                    "taskType" to "EDUCATION",
                    "instructions" to "Write a 1-2 sentence reflection explaining why legitimate tasks require proof and never require deposits.",
                    "rewardPoints" to 80L,
                    "sponsorId" to "sp_foundation",
                    "sponsorName" to "Task King Foundation",
                    "deadlineAt" to deadline7d,
                    "eligibilityNote" to "All active accounts",
                    "minAge" to 13L,
                    "requiresProof" to true,
                    "proofHint" to "Enter your 1-2 sentence reflection",
                    "quizOptions" to emptyList<String>(),
                    "quizCorrectIndex" to -1L,
                    "status" to "ACTIVE",
                    "createdBy" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                "task_special_ux_feedback" to mapOf(
                    "title" to "Atlas Mobile UX Feedback",
                    "description" to "Provide structured usability feedback for our sponsored research partner.",
                    "category" to "SPECIAL",
                    "taskType" to "FEEDBACK",
                    "instructions" to "Share three specific interface improvements you value most in productivity apps and optionally attach a mockup screenshot.",
                    "rewardPoints" to 200L,
                    "sponsorId" to "sp_atlas_research",
                    "sponsorName" to "Atlas Research Guild",
                    "deadlineAt" to deadline7d,
                    "eligibilityNote" to "18+ verified members recommended",
                    "minAge" to 18L,
                    "requiresProof" to true,
                    "proofHint" to "Written UX notes + optional screenshot",
                    "quizOptions" to emptyList<String>(),
                    "quizCorrectIndex" to -1L,
                    "status" to "ACTIVE",
                    "createdBy" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                "task_special_review" to mapOf(
                    "title" to "Community Guidelines Review",
                    "description" to "Review community moderation standards and submit your verification note.",
                    "category" to "SPECIAL",
                    "taskType" to "REVIEW",
                    "instructions" to "Confirm how our anti-duplicate policy protects fair reward distribution and submit a concise review summary.",
                    "rewardPoints" to 150L,
                    "sponsorId" to "sp_atlas_research",
                    "sponsorName" to "Atlas Research Guild",
                    "deadlineAt" to deadline7d,
                    "eligibilityNote" to "Active accounts in good standing",
                    "minAge" to 13L,
                    "requiresProof" to true,
                    "proofHint" to "Submit concise review summary",
                    "quizOptions" to emptyList<String>(),
                    "quizCorrectIndex" to -1L,
                    "status" to "ACTIVE",
                    "createdBy" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                "task_weekly_mission" to mapOf(
                    "title" to "Weekly Crown Achievement Mission",
                    "description" to "Multi-step weekly challenge: complete check-in, quiz, and attach verification notes.",
                    "category" to "WEEKLY",
                    "taskType" to "MULTI_STEP",
                    "instructions" to "Step 1: Complete a Daily Check-In. Step 2: Complete the Daily Quiz. Step 3: Submit a summary of your weekly goals.",
                    "rewardPoints" to 450L,
                    "sponsorId" to "sp_foundation",
                    "sponsorName" to "Task King Foundation",
                    "deadlineAt" to deadline7d,
                    "eligibilityNote" to "Active challengers",
                    "minAge" to 13L,
                    "requiresProof" to true,
                    "proofHint" to "Describe your completed steps & weekly goal",
                    "quizOptions" to emptyList<String>(),
                    "quizCorrectIndex" to -1L,
                    "status" to "ACTIVE",
                    "createdBy" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            starterTasks.forEach { (id, data) ->
                batch.set(db.collection("tasks").document(id), data)
            }

            batch.set(
                db.collection("announcements").document("ann_welcome_launch"),
                mapOf(
                    "title" to "Transparent Sponsor-Funded Rewards",
                    "body" to "Every Task King reward is backed by verified sponsors or the platform pool. Zero deposits, zero wagering, and full ledger traceability.",
                    "priority" to "INFO",
                    "active" to true,
                    "createdBy" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("announcements").document("ann_compliance_notice"),
                mapOf(
                    "title" to "Withdrawal Module Compliance Gate",
                    "body" to "Real-money payout methods remain disabled until legal, age-eligibility, identity, and payment-provider approvals are finalized.",
                    "priority" to "MAINTENANCE",
                    "active" to true,
                    "createdBy" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
            appendAuditLog(adminUid, adminEmail, "CATALOG_INITIALIZED", "tasks", "starter", "Seeded starter sponsors, 6 tasks, config, and announcements", "INFO")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun appendAuditLog(
        actorUid: String,
        actorEmail: String,
        action: String,
        targetCollection: String,
        targetId: String,
        details: String,
        severity: String
    ) {
        try {
            val id = "log_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(5)}"
            db.collection("audit_logs").document(id).set(
                mapOf(
                    "actorUid" to actorUid,
                    "actorEmail" to actorEmail.take(120),
                    "action" to action.take(80),
                    "targetCollection" to targetCollection.take(64),
                    "targetId" to targetId.take(128),
                    "details" to details.take(500),
                    "severity" to severity,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
        }
    }
}
