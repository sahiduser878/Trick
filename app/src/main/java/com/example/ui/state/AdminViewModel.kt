package com.example.ui.state

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdminUser
import com.example.data.model.Announcement
import com.example.data.model.AuditLog
import com.example.data.model.PlatformConfig
import com.example.data.model.RewardLedgerEntry
import com.example.data.model.SponsorAccount
import com.example.data.model.SupportTicket
import com.example.data.model.TaskItem
import com.example.data.model.TaskSubmission
import com.example.data.model.UserProfile
import com.example.data.remote.AdminRepository
import com.example.data.remote.TaskKingRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AdminViewModel(
    private val adminRepo: AdminRepository,
    private val userRepo: TaskKingRepository,
    val currentUserId: String
) : ViewModel() {

    private fun <T> Flow<T>.toAdminState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("AdminVM", "Error observing $label", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val allUsers: StateFlow<UiState<List<UserProfile>>> = adminRepo.observeAllUsers().toAdminState("users")
    val allTasks: StateFlow<UiState<List<TaskItem>>> = userRepo.observeTasks().toAdminState("tasks")
    val allSubmissions: StateFlow<UiState<List<TaskSubmission>>> = adminRepo.observeAllSubmissions().toAdminState("submissions")
    val allLedger: StateFlow<UiState<List<RewardLedgerEntry>>> = adminRepo.observeAllLedger().toAdminState("ledger")
    val allSponsors: StateFlow<UiState<List<SponsorAccount>>> = userRepo.observeSponsors().toAdminState("sponsors")
    val allTickets: StateFlow<UiState<List<SupportTicket>>> = adminRepo.observeAllSupportTickets().toAdminState("tickets")
    val allAnnouncements: StateFlow<UiState<List<Announcement>>> = userRepo.observeAnnouncements().toAdminState("announcements")
    val adminUsers: StateFlow<UiState<List<AdminUser>>> = adminRepo.observeAdminUsers().toAdminState("admins")
    val auditLogs: StateFlow<UiState<List<AuditLog>>> = adminRepo.observeAuditLogs().toAdminState("audit logs")
    val platformConfig: StateFlow<UiState<PlatformConfig>> = userRepo.observePlatformConfig().toAdminState("config")

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _adminToast = MutableStateFlow<String?>(null)
    val adminToast: StateFlow<String?> = _adminToast.asStateFlow()

    fun clearToast() {
        _adminToast.value = null
    }

    private fun runAdminOp(successMsg: String, block: suspend () -> Result<Any?>) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = block()
            _isBusy.value = false
            result.onSuccess {
                _adminToast.value = successMsg
            }.onFailure { err ->
                _adminToast.value = err.localizedMessage ?: "Admin operation failed."
            }
        }
    }

    fun seedStarterCatalog() = runAdminOp("Starter catalog, sponsors, and tasks published!") {
        adminRepo.seedStarterCatalog()
    }

    fun saveTask(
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
    ) = runAdminOp(if (existingTaskId == null) "Task created!" else "Task updated!") {
        adminRepo.saveTask(
            existingTaskId, title, description, category, taskType, instructions,
            rewardPoints, sponsor, deadlineDaysFromNow, eligibilityNote, minAge,
            requiresProof, proofHint, quizQuestion, quizOptions, quizCorrectIndex, status
        )
    }

    fun updateTaskStatus(task: TaskItem, newStatus: String) =
        runAdminOp("Task marked $newStatus") { adminRepo.updateTaskStatus(task, newStatus) }

    fun deleteTask(task: TaskItem) =
        runAdminOp("Task deleted") { adminRepo.deleteTask(task) }

    fun approveSubmission(submission: TaskSubmission) =
        runAdminOp("Approved & credited +${submission.rewardPoints} pts") {
            adminRepo.approveSubmission(submission)
        }

    fun rejectSubmission(submission: TaskSubmission, reason: String) =
        runAdminOp("Submission rejected with reason") {
            adminRepo.rejectSubmission(submission, reason)
        }

    fun toggleUserSuspension(user: UserProfile) =
        runAdminOp("Updated @${user.username} account status") {
            adminRepo.toggleUserSuspension(user)
        }

    fun createSponsor(name: String, org: String, desc: String, budget: Long) =
        runAdminOp("Sponsor account created") {
            adminRepo.createSponsor(name, org, desc, budget)
        }

    fun toggleSponsor(sponsor: SponsorAccount) =
        runAdminOp("Updated sponsor status") {
            adminRepo.toggleSponsorStatus(sponsor)
        }

    fun publishAnnouncement(title: String, body: String, priority: String) =
        runAdminOp("Announcement published") {
            adminRepo.publishAnnouncement(title, body, priority)
        }

    fun replyToTicket(ticket: SupportTicket, newStatus: String, reply: String) =
        runAdminOp("Support ticket updated") {
            adminRepo.replyToTicket(ticket, newStatus, reply)
        }

    fun updatePlatformConfig(config: PlatformConfig) =
        runAdminOp("Platform compliance settings saved") {
            adminRepo.updatePlatformConfig(config)
        }

    fun upsertAdminUser(uid: String, email: String, name: String, role: String, active: Boolean) =
        runAdminOp("Admin role updated") {
            adminRepo.upsertAdminUser(uid, email, name, role, active)
        }
}
