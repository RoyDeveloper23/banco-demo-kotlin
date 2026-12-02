package com.bancodemo.app.ui.transfers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.bancodemo.app.data.AppException
import com.bancodemo.app.data.ScheduledTransfersRepository
import com.bancodemo.app.data.userMessage
import com.bancodemo.app.domain.ScheduledTransfer
import com.bancodemo.app.domain.ScheduledTransferStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ScheduledTransferDetailUiState {
    data object Loading : ScheduledTransferDetailUiState
    data class Content(
        val transfer: ScheduledTransfer,
        val isCanceling: Boolean = false,
        val snackbarMessage: String? = null,
    ) : ScheduledTransferDetailUiState
    data class Error(val message: String) : ScheduledTransferDetailUiState
}

class ScheduledTransferDetailViewModel(
    private val transferId: String,
    private val repository: ScheduledTransfersRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<ScheduledTransferDetailUiState>(ScheduledTransferDetailUiState.Loading)
    val uiState: StateFlow<ScheduledTransferDetailUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        _uiState.value = ScheduledTransferDetailUiState.Loading
        viewModelScope.launch {
            _uiState.value = try {
                ScheduledTransferDetailUiState.Content(repository.getScheduledTransfer(transferId))
            } catch (e: AppException) {
                ScheduledTransferDetailUiState.Error(e.userMessage())
            }
        }
    }

    fun retry() = load()

    fun cancelTransfer() {
        val current = _uiState.value as? ScheduledTransferDetailUiState.Content ?: return
        if (current.isCanceling || current.transfer.status != ScheduledTransferStatus.PENDING) return

        _uiState.value = current.copy(isCanceling = true, snackbarMessage = null)
        viewModelScope.launch {
            _uiState.value = try {
                ScheduledTransferDetailUiState.Content(
                    transfer = repository.cancelScheduledTransfer(transferId),
                    snackbarMessage = "Transferencia cancelada.",
                )
            } catch (e: AppException) {
                val latest = _uiState.value as? ScheduledTransferDetailUiState.Content
                val transfer = try {
                    repository.getScheduledTransfer(transferId)
                } catch (_: AppException) {
                    null
                }
                if (latest == null) {
                    ScheduledTransferDetailUiState.Error(e.userMessage())
                } else {
                    latest.copy(
                        transfer = transfer ?: latest.transfer,
                        isCanceling = false,
                        snackbarMessage = e.userMessage(),
                    )
                }
            }
        }
    }

    companion object {
        fun factory(
            transferId: String,
            repository: ScheduledTransfersRepository,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { ScheduledTransferDetailViewModel(transferId, repository) }
        }
    }
}
