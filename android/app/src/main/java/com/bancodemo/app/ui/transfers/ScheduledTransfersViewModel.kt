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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ScheduledTransfersUiState(
    val selectedStatus: String = "all",
    val transfers: List<ScheduledTransfer> = emptyList(),
    val currentPage: Int = 0,
    val hasNextPage: Boolean = false,
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null,
    val loadMoreError: String? = null,
)

class ScheduledTransfersViewModel(
    private val repository: ScheduledTransfersRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScheduledTransfersUiState())
    val uiState: StateFlow<ScheduledTransfersUiState> = _uiState.asStateFlow()
    private var hasResumed = false

    init {
        loadFirstPage("all")
    }

    fun onScreenResumed() {
        if (hasResumed) loadFirstPage(_uiState.value.selectedStatus) else hasResumed = true
    }

    fun onStatusSelected(status: String) {
        require(status in STATUSES) { "Estado de transferencia desconocido: $status" }
        if (status == _uiState.value.selectedStatus) return

        _uiState.update { it.copy(selectedStatus = status, transfers = emptyList(), currentPage = 0) }
        loadFirstPage(status)
    }

    fun retry() {
        loadFirstPage(_uiState.value.selectedStatus)
    }

    fun loadNextPage() {
        val state = _uiState.value
        if (state.isLoading || state.isLoadingMore || !state.hasNextPage) return

        _uiState.update { it.copy(isLoadingMore = true, loadMoreError = null) }
        viewModelScope.launch {
            try {
                val next = repository.getScheduledTransfers(
                    page = state.currentPage + 1,
                    status = state.selectedStatus,
                )
                _uiState.update {
                    it.copy(
                        transfers = it.transfers + next.items,
                        currentPage = next.page,
                        hasNextPage = next.hasNextPage,
                        isLoadingMore = false,
                    )
                }
            } catch (e: AppException) {
                _uiState.update { it.copy(isLoadingMore = false, loadMoreError = e.userMessage()) }
            }
        }
    }

    private fun loadFirstPage(status: String) {
        _uiState.update {
            it.copy(
                isLoading = true,
                errorMessage = null,
                loadMoreError = null,
                hasNextPage = false,
            )
        }
        viewModelScope.launch {
            try {
                val page = repository.getScheduledTransfers(page = 1, status = status)
                _uiState.update {
                    it.copy(
                        transfers = page.items,
                        currentPage = page.page,
                        hasNextPage = page.hasNextPage,
                        isLoading = false,
                    )
                }
            } catch (e: AppException) {
                _uiState.update { it.copy(isLoading = false, errorMessage = e.userMessage()) }
            }
        }
    }

    companion object {
        private val STATUSES = setOf("all", "pending", "canceled")

        fun factory(repository: ScheduledTransfersRepository): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { ScheduledTransfersViewModel(repository) }
            }
    }
}
