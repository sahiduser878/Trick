package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.AdminUser
import com.example.data.model.Announcement
import com.example.data.model.AppNotification
import com.example.data.model.LeaderboardEntry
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class TaskKingRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun <T> Flow<T>.handleStreamError(op: OperationType, path: String, expectedUid: String): Flow<T> =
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

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User ID mismatch" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE)
                    else null
                }
                .handleStreamError(OperationType.GET, path, uid)
        )
    }

    fun observeTasks(): Flow<List<TaskItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("tasks")
                .snapshots()
                .map { snap ->
                    snap.toObjects(TaskItem::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleStreamError(OperationType.LIST, "tasks", uid)
        )
    }

    fun observeUserSubmissions(userId: String): Flow<List<TaskSubmission>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        emitAll(
            db.collection("task_submissions")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TaskSubmission::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .handleStreamError(OperationType.LIST, "task_submissions", uid)
        )
    }

    fun observeUserRewardLedger(userId: String): Flow<List<RewardLedgerEntry>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        emitAll(
            db.collection("reward_ledger")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(RewardLedgerEntry::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleStreamError(OperationType.LIST, "reward_ledger", uid)
        )
    }

    fun observeSponsors(): Flow<List<SponsorAccount>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("sponsor_accounts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SponsorAccount::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.allocatedBudgetPoints }
                }
                .handleStreamError(OperationType.LIST, "sponsor_accounts", uid)
        )
    }

    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("leaderboard")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LeaderboardEntry::class.java, ServerTimestampBehavior.ESTIMATE)
                        .filter { it.visible }
                        .sortedByDescending { it.approvedPoints }
                }
                .handleStreamError(OperationType.LIST, "leaderboard", uid)
        )
    }

    fun observeNotifications(userId: String): Flow<List<AppNotification>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        emitAll(
            db.collection("notifications")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AppNotification::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleStreamError(OperationType.LIST, "notifications", uid)
        )
    }

    fun observeAnnouncements(): Flow<List<Announcement>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("announcements")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Announcement::class.java, ServerTimestampBehavior.ESTIMATE)
                        .filter { it.active }
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleStreamError(OperationType.LIST, "announcements", uid)
        )
    }

    fun observeUserSupportTickets(userId: String): Flow<List<SupportTicket>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        emitAll(
            db.collection("support_tickets")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SupportTicket::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .handleStreamError(OperationType.LIST, "support_tickets", uid)
        )
    }

    fun observePlatformConfig(): Flow<PlatformConfig> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("platform_config").document("settings")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(PlatformConfig::class.java, ServerTimestampBehavior.ESTIMATE) ?: PlatformConfig()
                    } else {
                        PlatformConfig()
                    }
                }
                .handleStreamError(OperationType.GET, "platform_config/settings", uid)
        )
    }

    suspend fun checkIsAdmin(uid: String, email: String?, emailVerified: Boolean): Boolean {
        if (emailVerified && email == BOOTSTRAPPED_ADMIN_EMAIL) return true
        return try {
            val snap = db.collection("admin_users").document(uid).get().await()
            snap.exists() && (snap.getBoolean("active") == true)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun isUsernameAvailable(username: String): Result<Boolean> {
        val key = normalizeUsernameKey(username)
        return try {
            requireUserId()
            require(key.length in 3..30) { "Username must be 3 to 30 valid characters." }
            val doc = db.collection("usernames").document(key).get().await()
            Result.success(!doc.exists())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "usernames/$key")
            Result.failure(e)
        }
    }

    suspend fun registerUserProfile(
        username: String,
        ageBracket: String,
        guardianEmail: String?,
        guardianConsent: Boolean
    ): Result<Unit> {
        var path = "users"
        return try {
            val user = auth.currentUser ?: throw IllegalStateException("Not authenticated")
            val uid = user.uid
            val cleanUsername = username.trim()
            val usernameKey = normalizeUsernameKey(cleanUsername)
            require(cleanUsername.length in 3..30) { "Username must be 3-30 characters." }
            require(usernameKey.length in 3..30) { "Username must contain at least 3 letters/numbers." }
            if (ageBracket == "UNDER_18") {
                require(!guardianEmail.isNullOrBlank() && guardianConsent) {
                    "Members under 18 require guardian contact email and guardian consent."
                }
            }

            // Duplicate username check
            val existingReservation = db.collection("usernames").document(usernameKey).get().await()
            if (existingReservation.exists() && existingReservation.getString("userId") != uid) {
                logDuplicateAttempt(uid, user.email ?: "", cleanUsername)
                throw IllegalStateException("This username is already claimed. Duplicate accounts are prohibited.")
            }

            val email = user.email?.takeIf { it.isNotBlank() } ?: "member@taskking.app"
            val photoUrl = user.photoUrl?.toString()?.take(500)
            val batch = db.batch()

            val userRef = db.collection("users").document(uid)
            path = userRef.path
            val userMap = mutableMapOf<String, Any?>(
                "userId" to uid,
                "username" to cleanUsername,
                "email" to email,
                "photoUrl" to photoUrl,
                "bio" to "Verified Task King Challenger",
                "ageBracket" to ageBracket,
                "guardianEmail" to guardianEmail?.trim()?.takeIf { it.isNotEmpty() },
                "guardianConsent" to guardianConsent,
                "emailVerified" to user.isEmailVerified,
                "accountStatus" to "ACTIVE",
                "role" to "MEMBER",
                "approvedPoints" to 0L,
                "pendingPoints" to 0L,
                "completedTasksCount" to 0L,
                "streakDays" to 0L,
                "badges" to listOf("FOUNDING_MEMBER"),
                "privacyPublicLeaderboard" to true,
                "notificationsEnabled" to true,
                "termsAccepted" to true,
                "suspiciousFlags" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            batch.set(userRef, userMap)

            val reserveRef = db.collection("usernames").document(usernameKey)
            batch.set(
                reserveRef,
                mapOf(
                    "userId" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            val lbRef = db.collection("leaderboard").document(uid)
            val lbMap = mutableMapOf<String, Any?>(
                "userId" to uid,
                "username" to cleanUsername,
                "photoUrl" to photoUrl,
                "tierBadge" to "CHALLENGER",
                "approvedPoints" to 0L,
                "weeklyPoints" to 0L,
                "monthlyPoints" to 0L,
                "dailyPoints" to 0L,
                "completedTasksCount" to 0L,
                "visible" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            batch.set(lbRef, lbMap)

            val welcomeNotifRef = db.collection("notifications").document("welcome_${uid}")
            batch.set(
                welcomeNotifRef,
                mapOf(
                    "userId" to uid,
                    "title" to "Welcome to Task King",
                    "body" to "Your account is active. Browse Daily, Special, and Weekly tasks funded by verified sponsors.",
                    "type" to "SECURITY",
                    "read" to false,
                    "relatedId" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            val logRef = db.collection("audit_logs").document("reg_${uid}")
            batch.set(
                logRef,
                mapOf(
                    "actorUid" to uid,
                    "actorEmail" to email,
                    "action" to "USER_REGISTERED",
                    "targetCollection" to "users",
                    "targetId" to uid,
                    "details" to "Registered handle @$cleanUsername ($ageBracket)",
                    "severity" to "INFO",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun logDuplicateAttempt(uid: String, email: String, attemptedUsername: String) {
        try {
            val id = "dup_${uid}_${System.currentTimeMillis()}"
            db.collection("audit_logs").document(id).set(
                mapOf(
                    "actorUid" to uid,
                    "actorEmail" to email,
                    "action" to "DUPLICATE_CHECK",
                    "targetCollection" to "usernames",
                    "targetId" to normalizeUsernameKey(attemptedUsername),
                    "details" to "Blocked duplicate handle attempt: $attemptedUsername",
                    "severity" to "WARNING",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
        }
    }

    suspend fun updateProfilePreferences(
        userId: String,
        bio: String,
        photoUrl: String?,
        privacyPublicLeaderboard: Boolean,
        notificationsEnabled: Boolean
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanBio = bio.trim().take(240)
            val cleanPhoto = photoUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(500)

            val batch = db.batch()
            val userUpdates = mutableMapOf<String, Any?>(
                "bio" to cleanBio,
                "photoUrl" to cleanPhoto,
                "privacyPublicLeaderboard" to privacyPublicLeaderboard,
                "notificationsEnabled" to notificationsEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            batch.update(db.collection("users").document(uid), userUpdates)

            val lbUpdates = mutableMapOf<String, Any?>(
                "photoUrl" to cleanPhoto,
                "visible" to privacyPublicLeaderboard,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            batch.update(db.collection("leaderboard").document(uid), lbUpdates)

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun startTask(task: TaskItem, profile: UserProfile): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val subId = buildSubmissionDocId(uid, task)
        val path = "task_submissions/$subId"
        return try {
            require(profile.accountStatus == "ACTIVE") { "Your account is currently suspended." }
            require(task.status == "ACTIVE" && !task.expiredByTime) { "This task is no longer active." }
            if (task.minAge >= 18 && !profile.adultEligible) {
                throw IllegalStateException("This task requires age 18+ eligibility.")
            }

            val existing = db.collection("task_submissions").document(subId).get().await()
            if (existing.exists()) {
                return Result.success(subId)
            }

            val payload = mapOf(
                "userId" to uid,
                "username" to profile.username,
                "taskId" to task.id,
                "taskTitle" to task.title,
                "taskCategory" to task.category,
                "rewardPoints" to task.rewardPoints,
                "sponsorId" to task.sponsorId,
                "sponsorName" to task.sponsorName,
                "status" to "STARTED",
                "proofText" to "",
                "quizSelectedIndex" to -1L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("task_submissions").document(subId).set(payload).await()
            Result.success(subId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitTaskProof(
        task: TaskItem,
        profile: UserProfile,
        proofText: String,
        proofImageUri: String?,
        quizSelectedIndex: Int
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val subId = buildSubmissionDocId(uid, task)
        val ledgerId = "tx_$subId"
        val path = "task_submissions/$subId"

        return try {
            require(profile.accountStatus == "ACTIVE") { "Suspended accounts cannot submit tasks." }
            require(task.status == "ACTIVE" && !task.expiredByTime) { "Task is inactive or expired." }
            if (task.minAge >= 18 && !profile.adultEligible) {
                throw IllegalStateException("Age 18+ eligibility is required for this task.")
            }
            if (task.requiresProof) {
                require(proofText.trim().length >= 5 || !proofImageUri.isNullOrBlank()) {
                    "Please enter proof details (at least 5 characters) or attach a proof image."
                }
            }
            if (task.quizOptions.isNotEmpty()) {
                require(quizSelectedIndex in task.quizOptions.indices) {
                    "Please select an answer option for the quiz."
                }
            }

            val txId = "TK-TX-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
            val existingSnap = db.collection("task_submissions").document(subId).get().await()
            val subRef = db.collection("task_submissions").document(subId)
            val ledgerRef = db.collection("reward_ledger").document(ledgerId)
            val batch = db.batch()

            val cleanProofText = proofText.trim().ifEmpty {
                if (task.quizOptions.isNotEmpty() && quizSelectedIndex in task.quizOptions.indices) {
                    "Quiz response: ${task.quizOptions[quizSelectedIndex]}"
                } else {
                    "Task completion confirmed by @${profile.username}"
                }
            }.take(1500)
            val cleanImage = proofImageUri?.trim()?.takeIf { it.isNotEmpty() }?.take(500)

            if (existingSnap.exists()) {
                val existingStatus = existingSnap.getString("status") ?: ""
                if (existingStatus != "STARTED") {
                    throw IllegalStateException("Duplicate submission blocked: task already $existingStatus.")
                }
                val updateMap = mutableMapOf<String, Any?>(
                    "status" to "SUBMITTED",
                    "proofText" to cleanProofText,
                    "proofImageUri" to cleanImage,
                    "quizSelectedIndex" to quizSelectedIndex.toLong(),
                    "transactionRef" to txId,
                    "submittedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                batch.update(subRef, updateMap)
            } else {
                val createMap = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "username" to profile.username,
                    "taskId" to task.id,
                    "taskTitle" to task.title,
                    "taskCategory" to task.category,
                    "rewardPoints" to task.rewardPoints,
                    "sponsorId" to task.sponsorId,
                    "sponsorName" to task.sponsorName,
                    "status" to "SUBMITTED",
                    "proofText" to cleanProofText,
                    "proofImageUri" to cleanImage,
                    "quizSelectedIndex" to quizSelectedIndex.toLong(),
                    "transactionRef" to txId,
                    "submittedAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                batch.set(subRef, createMap)
            }

            val ledgerMap = mapOf(
                "transactionId" to txId,
                "userId" to uid,
                "username" to profile.username,
                "taskId" to task.id,
                "taskTitle" to task.title,
                "submissionId" to subId,
                "sponsorId" to task.sponsorId,
                "sponsorName" to task.sponsorName,
                "amountPoints" to task.rewardPoints,
                "status" to "PENDING",
                "note" to "Awaiting verification from ${task.sponsorName} / Admin review",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(ledgerRef, ledgerMap)

            batch.commit().await()
            Result.success(txId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notifId: String): Result<Unit> {
        val path = "notifications/$notifId"
        return try {
            requireUserId()
            db.collection("notifications").document(notifId)
                .update("read", true)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createSupportTicket(
        profile: UserProfile,
        subject: String,
        category: String,
        message: String
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val ticketId = "tkt_${UUID.randomUUID().toString().take(10)}"
        val path = "support_tickets/$ticketId"
        return try {
            require(subject.trim().length in 3..120) { "Subject must be 3 to 120 characters." }
            require(message.trim().length in 5..1500) { "Message must be 5 to 1500 characters." }
            val payload = mapOf(
                "userId" to uid,
                "username" to profile.username,
                "subject" to subject.trim(),
                "category" to category,
                "message" to message.trim(),
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("support_tickets").document(ticketId).set(payload).await()
            Result.success(ticketId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun buildSubmissionDocId(uid: String, task: TaskItem): String {
        return if (task.taskType == "CHECK_IN") {
            val dateKey = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
            "${uid}_${task.id}_$dateKey"
        } else {
            "${uid}_${task.id}"
        }
    }

    private fun normalizeUsernameKey(username: String): String {
        return username.trim().lowercase(Locale.US).replace(Regex("[^a-z0-9_]"), "_")
    }

    companion object {
        const val BOOTSTRAPPED_ADMIN_EMAIL = "sahid50534@gmail.com"
    }
}
