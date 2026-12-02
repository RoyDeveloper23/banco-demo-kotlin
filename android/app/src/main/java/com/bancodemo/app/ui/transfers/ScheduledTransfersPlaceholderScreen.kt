package com.bancodemo.app.ui.transfers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bancodemo.app.domain.ScheduledTransfer
import com.bancodemo.app.domain.ScheduledTransferStatus
import com.bancodemo.app.ui.Formatters

@Composable
fun ScheduledTransfersScreenHost(
    viewModel: ScheduledTransfersViewModel,
    onCreateClick: () -> Unit,
    onOpenDetail: (String) -> Unit,
    onBack: (() -> Unit)? = null,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ScheduledTransfersScreen(
        state = state,
        onStatusSelected = viewModel::onStatusSelected,
        onRetry = viewModel::retry,
        onLoadMore = viewModel::loadNextPage,
        onCreateClick = onCreateClick,
        onOpenDetail = onOpenDetail,
        onBack = onBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduledTransfersScreen(
    state: ScheduledTransfersUiState,
    onStatusSelected: (String) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onCreateClick: () -> Unit,
    onOpenDetail: (String) -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Transferencias programadas") },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onCreateClick) {
                Icon(Icons.Default.Add, contentDescription = "Programar transferencia")
            }
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "filters") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    STATUS_FILTERS.forEach { (status, label) ->
                        FilterChip(
                            selected = state.selectedStatus == status,
                            onClick = { onStatusSelected(status) },
                            label = { Text(label) },
                        )
                    }
                }
            }

            when {
                state.isLoading -> item(key = "loading") {
                    TransferMessage { CircularProgressIndicator() }
                }

                state.errorMessage != null -> item(key = "error") {
                    TransferMessage {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(state.errorMessage)
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = onRetry) { Text("Reintentar") }
                        }
                    }
                }

                state.transfers.isEmpty() -> item(key = "empty") {
                    TransferMessage {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("No hay transferencias para este filtro.")
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = onCreateClick) { Text("Programar transferencia") }
                        }
                    }
                }

                else -> {
                    items(state.transfers, key = ScheduledTransfer::id) { transfer ->
                        ScheduledTransferCard(
                            transfer = transfer,
                            onClick = { onOpenDetail(transfer.id) },
                        )
                    }
                    item(key = "footer") {
                        TransferListFooter(
                            hasNextPage = state.hasNextPage,
                            isLoadingMore = state.isLoadingMore,
                            error = state.loadMoreError,
                            onLoadMore = onLoadMore,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduledTransferCard(transfer: ScheduledTransfer, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(transfer.destinationAlias, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Programada para ${Formatters.dateTime(transfer.scheduledForUtc)}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Text(
                    Formatters.money(transfer.amount, transfer.currency),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(8.dp))
            val isPending = transfer.status == ScheduledTransferStatus.PENDING
            Surface(
                shape = MaterialTheme.shapes.small,
                color = if (isPending) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.secondaryContainer
                },
            ) {
                Text(
                    text = if (isPending) "Pendiente" else "Cancelada",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

@Composable
private fun TransferMessage(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun TransferListFooter(
    hasNextPage: Boolean,
    isLoadingMore: Boolean,
    error: String?,
    onLoadMore: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when {
            isLoadingMore -> CircularProgressIndicator(Modifier.size(28.dp))
            error != null -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(error)
                TextButton(onClick = onLoadMore) { Text("Reintentar") }
            }
            hasNextPage -> OutlinedButton(onClick = onLoadMore) { Text("Cargar más") }
            else -> Text("No hay más transferencias", style = MaterialTheme.typography.bodySmall)
        }
    }
}

private val STATUS_FILTERS = listOf(
    "all" to "Todas",
    "pending" to "Pendientes",
    "canceled" to "Canceladas",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduledTransferDestinationPlaceholderScreen(
    title: String,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.Center,
        ) {
            Text("Disponible en una próxima fase.")
        }
    }
}
