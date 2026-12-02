package com.bancodemo.app.ui.transfers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bancodemo.app.domain.ScheduledTransfer
import com.bancodemo.app.domain.ScheduledTransferStatus
import com.bancodemo.app.ui.Formatters

@Composable
fun ScheduledTransferDetailScreenHost(
    viewModel: ScheduledTransferDetailViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ScheduledTransferDetailScreen(
        state = state,
        onRetry = viewModel::retry,
        onCancel = viewModel::cancelTransfer,
        onBack = onBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduledTransferDetailScreen(
    state: ScheduledTransferDetailUiState,
    onRetry: () -> Unit,
    onCancel: () -> Unit,
    onBack: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showCancelConfirmation by rememberSaveable { mutableStateOf(false) }

    val content = state as? ScheduledTransferDetailUiState.Content
    LaunchedEffect(content?.snackbarMessage) {
        content?.snackbarMessage?.let { snackbarHostState.showSnackbar(it) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detalle de transferencia") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when (val current = state) {
                ScheduledTransferDetailUiState.Loading ->
                    CircularProgressIndicator(Modifier.align(Alignment.Center))

                is ScheduledTransferDetailUiState.Error ->
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(current.message)
                        TextButton(onClick = onRetry) { Text("Reintentar") }
                    }

                is ScheduledTransferDetailUiState.Content -> ScheduledTransferDetailContent(
                    transfer = current.transfer,
                    isCanceling = current.isCanceling,
                    onCancelClick = { showCancelConfirmation = true },
                )
            }
        }
    }

    if (showCancelConfirmation && content?.transfer?.status == ScheduledTransferStatus.PENDING) {
        AlertDialog(
            onDismissRequest = { showCancelConfirmation = false },
            title = { Text("Cancelar transferencia") },
            text = { Text("¿Quieres cancelar esta transferencia programada?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCancelConfirmation = false
                        onCancel()
                    },
                ) { Text("Cancelar transferencia") }
            },
            dismissButton = {
                TextButton(onClick = { showCancelConfirmation = false }) { Text("Volver") }
            },
        )
    }
}

@Composable
private fun ScheduledTransferDetailContent(
    transfer: ScheduledTransfer,
    isCanceling: Boolean,
    onCancelClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(transfer.destinationAlias, style = MaterialTheme.typography.headlineSmall)
        Text(
            Formatters.money(transfer.amount, transfer.currency),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        TransferDetailRow("Fecha", Formatters.dateTime(transfer.scheduledForUtc))
        TransferDetailRow(
            "Estado",
            if (transfer.status == ScheduledTransferStatus.PENDING) "Pendiente" else "Cancelada",
        )
        TransferDetailRow("Nota", transfer.note ?: "Sin descripción")
        TransferDetailRow("ID", transfer.id)
        if (transfer.status == ScheduledTransferStatus.PENDING) {
            Button(onClick = onCancelClick, enabled = !isCanceling) {
                if (isCanceling) {
                    CircularProgressIndicator()
                } else {
                    Text("Cancelar transferencia")
                }
            }
        }
    }
}

@Composable
private fun TransferDetailRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}
