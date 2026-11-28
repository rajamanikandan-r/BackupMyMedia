package com.backupmymedia.app.ui.sync

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.*
import com.backupmymedia.app.data.sync.SyncWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SyncUiState(
    val isSyncing: Boolean = false,
    val message: String = "Tap 'Start Sync' to back up photos from this device.",
    val progressTotal: Int = 0,
    val progressDone: Int = 0,
    val uploaded: Int = 0,
    val skipped: Int = 0,
)

@HiltViewModel
class SyncViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SyncUiState())
    val uiState: StateFlow<SyncUiState> = _uiState

    private val workManager = WorkManager.getInstance(context)

    fun startSync() {
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()

        workManager.enqueueUniqueWork(
            "photo_sync",
            ExistingWorkPolicy.KEEP,
            request,
        )

        _uiState.update { it.copy(isSyncing = true, message = "Starting sync…") }

        viewModelScope.launch {
            workManager.getWorkInfosForUniqueWorkFlow("photo_sync")
                .collect { workInfos ->
                    val info = workInfos.firstOrNull() ?: return@collect
                    when (info.state) {
                        WorkInfo.State.RUNNING -> {
                            val progress = info.progress
                            _uiState.update {
                                it.copy(
                                    isSyncing = true,
                                    message = progress.getString(SyncWorker.KEY_PROGRESS_MESSAGE) ?: "Syncing…",
                                    progressTotal = progress.getInt(SyncWorker.KEY_PROGRESS_TOTAL, 0),
                                    progressDone = progress.getInt(SyncWorker.KEY_PROGRESS_DONE, 0),
                                    uploaded = progress.getInt(SyncWorker.KEY_PROGRESS_UPLOADED, 0),
                                    skipped = progress.getInt(SyncWorker.KEY_PROGRESS_SKIPPED, 0),
                                )
                            }
                        }
                        WorkInfo.State.SUCCEEDED -> {
                            val output = info.outputData
                            _uiState.update {
                                it.copy(
                                    isSyncing = false,
                                    message = info.progress.getString(SyncWorker.KEY_PROGRESS_MESSAGE)
                                        ?: "Sync complete.",
                                )
                            }
                        }
                        WorkInfo.State.FAILED -> {
                            _uiState.update {
                                it.copy(isSyncing = false, message = "Sync failed. Check your connection and try again.")
                            }
                        }
                        WorkInfo.State.CANCELLED -> {
                            _uiState.update { it.copy(isSyncing = false, message = "Sync cancelled.") }
                        }
                        else -> {}
                    }
                }
        }
    }

    fun cancelSync() {
        workManager.cancelUniqueWork("photo_sync")
    }
}
