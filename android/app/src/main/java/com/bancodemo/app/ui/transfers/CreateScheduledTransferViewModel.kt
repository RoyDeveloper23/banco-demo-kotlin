package com.bancodemo.app.ui.transfers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.bancodemo.app.data.AppException
import com.bancodemo.app.data.ScheduledTransfersRepository
import com.bancodemo.app.data.userMessage
import com.bancodemo.app.domain.CreateScheduledTransferInput
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

data class CreateScheduledTransferUiState(
    val destinationAlias: String = "",
    val amountText: String = "",
    val scheduledDate: LocalDate? = null,
    val scheduledTime: String = "09:00",
    val noteText: String = "",
    val aliasError: String? = null,
    val amountError: String? = null,
    val dateError: String? = null,
    val noteError: String? = null,
    val isSubmitting: Boolean = false,
    val submitError: String? = null,
    val created: Boolean = false,
)

class CreateScheduledTransferViewModel(
    private val repository: ScheduledTransfersRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateScheduledTransferUiState())
    val uiState: StateFlow<CreateScheduledTransferUiState> = _uiState.asStateFlow()

    fun onDestinationAliasChange(value: String) =
        _uiState.update { it.copy(destinationAlias = value, aliasError = null, submitError = null) }

    fun onAmountChange(value: String) =
        _uiState.update { it.copy(amountText = value, amountError = null, submitError = null) }

    fun onScheduledDateChange(value: LocalDate?) =
        _uiState.update { it.copy(scheduledDate = value, dateError = null, submitError = null) }

    fun onScheduledTimeChange(value: String) =
        _uiState.update { it.copy(scheduledTime = value, dateError = null, submitError = null) }

    fun onNoteChange(value: String) =
        _uiState.update { it.copy(noteText = value, noteError = null, submitError = null) }

    fun submit() {
        val state = _uiState.value
        if (state.isSubmitting) return

        val alias = state.destinationAlias.trim()
        val aliasError = if (alias.length !in 3..60) {
            "El destinatario debe tener entre 3 y 60 caracteres."
        } else {
            null
        }

        val amount = state.amountText.trim().toBigDecimalOrNull()
        val amountError = when {
            amount == null -> "Ingresa un monto decimal válido."
            amount <= BigDecimal.ZERO -> "El monto debe ser mayor que 0."
            amount > MAX_AMOUNT -> "El monto no puede superar 5000 USD."
            amount.stripTrailingZeros().scale() > 2 -> "El monto admite como máximo 2 decimales."
            else -> null
        }

        val time = try {
            LocalTime.parse(state.scheduledTime, DateTimeFormatter.ofPattern("HH:mm"))
        } catch (_: DateTimeParseException) {
            null
        }
        val scheduledForUtc = if (state.scheduledDate != null && time != null) {
            LocalDateTime.of(state.scheduledDate, time).toInstant(ZoneOffset.UTC)
        } else {
            null
        }
        val dateError = when {
            state.scheduledDate == null -> "Selecciona una fecha."
            time == null -> "Ingresa una hora válida en formato HH:mm."
            scheduledForUtc == null || !scheduledForUtc.isAfter(Instant.now()) ->
                "La fecha y hora programadas deben ser futuras."
            else -> null
        }

        val note = state.noteText.trim()
        val noteError = if (note.length > 140) "La nota admite como máximo 140 caracteres." else null
        _uiState.update {
            it.copy(
                aliasError = aliasError,
                amountError = amountError,
                dateError = dateError,
                noteError = noteError,
                submitError = null,
            )
        }
        if (aliasError != null || amountError != null || dateError != null || noteError != null ||
            amount == null || scheduledForUtc == null
        ) return

        val input = CreateScheduledTransferInput(
            destinationAlias = alias,
            amount = amount,
            scheduledForUtc = scheduledForUtc,
            note = note.ifEmpty { null },
        )
        _uiState.update { it.copy(isSubmitting = true) }
        viewModelScope.launch {
            try {
                repository.createScheduledTransfer(input)
                _uiState.update { it.copy(isSubmitting = false, created = true) }
            } catch (e: AppException) {
                _uiState.update { it.copy(isSubmitting = false, submitError = e.userMessage()) }
            }
        }
    }

    companion object {
        private val MAX_AMOUNT = BigDecimal("5000")

        fun factory(repository: ScheduledTransfersRepository): ViewModelProvider.Factory =
            viewModelFactory { initializer { CreateScheduledTransferViewModel(repository) } }
    }
}
