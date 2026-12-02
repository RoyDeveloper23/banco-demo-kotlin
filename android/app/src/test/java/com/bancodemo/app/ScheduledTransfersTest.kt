package com.bancodemo.app

import com.bancodemo.app.data.AppException
import com.bancodemo.app.data.ScheduledTransfersRepository
import com.bancodemo.app.domain.CreateScheduledTransferInput
import com.bancodemo.app.domain.ScheduledTransfer
import com.bancodemo.app.domain.ScheduledTransferStatus
import com.bancodemo.app.domain.ScheduledTransfersPage
import com.bancodemo.app.ui.transfers.CreateScheduledTransferViewModel
import com.bancodemo.app.ui.transfers.ScheduledTransferDetailUiState
import com.bancodemo.app.ui.transfers.ScheduledTransferDetailViewModel
import com.bancodemo.app.ui.transfers.ScheduledTransfersViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class ScheduledTransfersTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun initialLoad_returnsTransfers() {
        val viewModel = ScheduledTransfersViewModel(FakeScheduledTransfersRepository())

        assertEquals(2, viewModel.uiState.value.transfers.size)
        assertEquals("all", viewModel.uiState.value.selectedStatus)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun selectingStatus_filtersTransfers() {
        val viewModel = ScheduledTransfersViewModel(FakeScheduledTransfersRepository())

        viewModel.onStatusSelected("pending")
        assertTrue(viewModel.uiState.value.transfers.all { it.status == ScheduledTransferStatus.PENDING })

        viewModel.onStatusSelected("canceled")
        assertEquals(1, viewModel.uiState.value.transfers.size)
        assertTrue(viewModel.uiState.value.transfers.all { it.status == ScheduledTransferStatus.CANCELED })
    }

    @Test
    fun listError_retryLoadsTransfers() {
        val repository = FakeScheduledTransfersRepository().apply { listFailures = 1 }
        val viewModel = ScheduledTransfersViewModel(repository)

        assertNotNull(viewModel.uiState.value.errorMessage)
        viewModel.retry()

        assertNull(viewModel.uiState.value.errorMessage)
        assertEquals(2, viewModel.uiState.value.transfers.size)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun detailLoadsById_andCancelUpdatesStatus() {
        val repository = FakeScheduledTransfersRepository()
        val viewModel = ScheduledTransferDetailViewModel("trf-0001", repository)

        val loaded = viewModel.uiState.value as ScheduledTransferDetailUiState.Content
        assertEquals("trf-0001", loaded.transfer.id)

        viewModel.cancelTransfer()
        val canceled = viewModel.uiState.value as ScheduledTransferDetailUiState.Content
        assertEquals(ScheduledTransferStatus.CANCELED, canceled.transfer.status)
        assertNotNull(canceled.snackbarMessage)
    }

    @Test
    fun cancelConflict_refreshesAlreadyCanceledTransfer() {
        val repository = FakeScheduledTransfersRepository().apply {
            cancelFailure = AppException.Conflict(
                code = "TRANSFER_ALREADY_CANCELED",
                serverMessage = "La transferencia ya está cancelada.",
            )
        }
        val viewModel = ScheduledTransferDetailViewModel("trf-0001", repository)

        viewModel.cancelTransfer()

        val state = viewModel.uiState.value as ScheduledTransferDetailUiState.Content
        assertEquals(ScheduledTransferStatus.CANCELED, state.transfer.status)
        assertNotNull(state.snackbarMessage)
        assertFalse(state.isCanceling)
    }

    @Test
    fun createRejectsEmptyOrShortAlias() {
        listOf("", "ab").forEach { alias ->
            val repository = FakeScheduledTransfersRepository()
            val viewModel = validCreateViewModel(repository, alias = alias)

            viewModel.submit()

            assertNotNull(viewModel.uiState.value.aliasError)
            assertTrue(repository.created.isEmpty())
        }
    }

    @Test
    fun createRejectsNonPositiveAndOverLimitAmounts() {
        listOf("0", "-0.01", "5000.01", "1.001").forEach { amount ->
            val repository = FakeScheduledTransfersRepository()
            val viewModel = validCreateViewModel(repository, amount = amount)

            viewModel.submit()

            assertNotNull(viewModel.uiState.value.amountError)
            assertTrue(repository.created.isEmpty())
        }
    }

    @Test
    fun createRejectsPastDate() {
        val repository = FakeScheduledTransfersRepository()
        val viewModel = validCreateViewModel(repository).apply {
            onScheduledDateChange(LocalDate.of(2000, 1, 1))
        }

        viewModel.submit()

        assertNotNull(viewModel.uiState.value.dateError)
        assertTrue(repository.created.isEmpty())
    }

    @Test
    fun createSubmitsValidInput() {
        val repository = FakeScheduledTransfersRepository()
        val date = LocalDate.of(2099, 1, 1)
        val viewModel = validCreateViewModel(repository, date = date)

        viewModel.submit()

        val input = repository.created.single()
        assertEquals("Cuenta destino", input.destinationAlias)
        assertEquals(BigDecimal("25.50"), input.amount)
        assertEquals(date.atTime(9, 0).toInstant(ZoneOffset.UTC), input.scheduledForUtc)
        assertEquals("Prueba", input.note)
        assertTrue(viewModel.uiState.value.created)
        assertFalse(viewModel.uiState.value.isSubmitting)
    }

    private fun validCreateViewModel(
        repository: FakeScheduledTransfersRepository,
        alias: String = "Cuenta destino",
        amount: String = "25.50",
        date: LocalDate = LocalDate.of(2099, 1, 1),
    ) = CreateScheduledTransferViewModel(repository).apply {
        onDestinationAliasChange(alias)
        onAmountChange(amount)
        onScheduledDateChange(date)
        onScheduledTimeChange("09:00")
        onNoteChange(" Prueba ")
    }
}

private class FakeScheduledTransfersRepository(
    initialTransfers: List<ScheduledTransfer> = listOf(
        transfer("trf-0001", ScheduledTransferStatus.PENDING),
        transfer("trf-0002", ScheduledTransferStatus.CANCELED),
    ),
) : ScheduledTransfersRepository {
    val transfers = initialTransfers.toMutableList()
    val created = mutableListOf<CreateScheduledTransferInput>()
    var listFailures = 0
    var cancelFailure: AppException? = null

    override suspend fun getScheduledTransfers(page: Int, pageSize: Int, status: String): ScheduledTransfersPage {
        if (listFailures > 0) {
            listFailures--
            throw AppException.Conflict(code = null, serverMessage = "Error temporal.")
        }
        val filtered = transfers.filter {
            status == "all" || it.status.name.equals(status, ignoreCase = true)
        }
        return ScheduledTransfersPage(
            items = filtered.drop((page - 1) * pageSize).take(pageSize),
            page = page,
            totalItems = filtered.size,
            hasNextPage = filtered.size > page * pageSize,
        )
    }

    override suspend fun getScheduledTransfer(id: String): ScheduledTransfer =
        transfers.first { it.id == id }

    override suspend fun createScheduledTransfer(input: CreateScheduledTransferInput): ScheduledTransfer {
        created += input
        return transfer("trf-created", ScheduledTransferStatus.PENDING).copy(
            destinationAlias = input.destinationAlias,
            amount = input.amount,
            scheduledForUtc = input.scheduledForUtc,
            note = input.note,
        )
    }

    override suspend fun cancelScheduledTransfer(id: String): ScheduledTransfer {
        val current = getScheduledTransfer(id)
        val failure = cancelFailure
        if (failure != null) {
            val canceled = current.copy(status = ScheduledTransferStatus.CANCELED)
            transfers[transfers.indexOf(current)] = canceled
            throw failure
        }
        val canceled = current.copy(status = ScheduledTransferStatus.CANCELED)
        transfers[transfers.indexOf(current)] = canceled
        return canceled
    }

    companion object {
        private fun transfer(id: String, status: ScheduledTransferStatus) = ScheduledTransfer(
            id = id,
            destinationAlias = "Cuenta $id",
            amount = BigDecimal("25.50"),
            currency = "USD",
            scheduledForUtc = Instant.parse("2099-01-01T09:00:00Z"),
            note = null,
            status = status,
        )
    }
}
