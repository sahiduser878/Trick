package com.example.ui.state

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class TaskKingViewModel(
    private val repository: TaskKingRepository,
    val currentUserId: String,
    private val userEmail: String?,
    private val emailVerified: Boolean
) : ViewModel() {

    private fun <T> Flow<T>.toUiStateFlow(tagLabel: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("TaskKingVM", "Error observing $tagLabel", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $tagLabel"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val userProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toUiStateFlow("profile")

    val tasks: StateFlow<UiState<List<TaskItem>>> =
        repository.observeTasks().toUiStateFlow("tasks")

    val submissions: StateFlow<UiState<List<TaskSubmission>>> =
        repository.observeUserSubmissions(currentUserId).toUiStateFlow("submissions")

    val rewardLedger: StateFlow<UiState<List<RewardLedgerEntry>>> =
        repository.observeUserRewardLedger(currentUserId).toUiStateFlow("reward ledger")

    val sponsors: StateFlow<UiState<List<SponsorAccount>>> =
        repository.observeSponsors().toUiStateFlow("sponsors")

    val leaderboard: StateFlow<UiState<List<LeaderboardEntry>>> =
        repository.observeLeaderboard().toUiStateFlow("leaderboard")

    val notifications: StateFlow<UiState<List<AppNotification>>> =
        repository.observeNotifications(currentUserId).toUiStateFlow("notifications")

    val announcements: StateFlow<UiState<List<Announcement>>> =
        repository.observeAnnouncements().toUiStateFlow("announcements")

    val supportTickets: StateFlow<UiState<List<SupportTicket>>> =
        repository.observeUserSupportTickets(currentUserId).toUiStateFlow("support tickets")

    val platformConfig: StateFlow<UiState<PlatformConfig>> =
        repository.observePlatformConfig().toUiStateFlow("platform config")

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    init {
        refreshAdminStatus()
    }

    fun refreshAdminStatus() {
        viewModelScope.launch {
            _isAdmin.value = repository.checkIsAdmin(currentUserId, userEmail, emailVerified)
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun setFeedback(msg: String) {
        _feedbackMessage.value = msg
    }

    fun registerProfile(
        username: String,
        ageBracket: String,
        guardianEmail: String?,
        guardianConsent: Boolean
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.registerUserProfile(username, ageBracket, guardianEmail, guardianConsent)
            _isMutating.value = false
            result.onSuccess {
                _feedbackMessage.value = "Account created! Welcome to Task King."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Registration failed."
            }
        }
    }

    fun updateProfilePreferences(
        bio: String,
        photoUrl: String?,
        privacyPublicLeaderboard: Boolean,
        notificationsEnabled: Boolean
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.updateProfilePreferences(
                currentUserId, bio, photoUrl, privacyPublicLeaderboard, notificationsEnabled
            )
            _isMutating.value = false
            result.onSuccess {
                _feedbackMessage.value = "Profile & privacy settings saved."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Failed to update settings."
            }
        }
    }

    fun startTask(task: TaskItem, profile: UserProfile) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.startTask(task, profile)
            _isMutating.value = false
            result.onSuccess {
                _feedbackMessage.value = "Task started! Complete the steps and submit proof."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Could not start task."
            }
        }
    }

    fun submitTaskProof(
        task: TaskItem,
        profile: UserProfile,
        proofText: String,
        proofImageUri: String?,
        quizSelectedIndex: Int,
        onSubmitted: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.submitTaskProof(task, profile, proofText, proofImageUri, quizSelectedIndex)
            _isMutating.value = false
            result.onSuccess { txRef ->
                _feedbackMessage.value = "Submitted for review! Ref: $txRef"
                onSubmitted()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Submission failed."
            }
        }
    }

    fun markNotificationRead(notifId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notifId)
        }
    }

    fun createSupportTicket(
        profile: UserProfile,
        subject: String,
        category: String,
        message: String,
        onCreated: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.createSupportTicket(profile, subject, category, message)
            _isMutating.value = false
            result.onSuccess {
                _feedbackMessage.value = "Support ticket opened. Our team will respond shortly."
                onCreated()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Could not submit ticket."
            }
        }
    }

    fun submissionForTask(task: TaskItem, list: List<TaskSubmission>): TaskSubmission? {
        val targetId = repository.buildSubmissionDocId(currentUserId, task)
        return list.firstOrNull { it.id == targetId }
    }
}
