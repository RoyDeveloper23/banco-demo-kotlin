package com.bancodemo.app.domain

import java.math.BigDecimal
import java.time.Instant

data class AccountSummary(
    val accountId: String,
    val alias: String,
    val currency: String,
    val availableBalance: BigDecimal,
    val lastUpdated: Instant,
)

enum class MovementKind { CREDIT, DEBIT }

enum class MovementFilter(val query: String, val label: String) {
    ALL("all", "Todos"),
    CREDIT("credit", "Ingresos"),
    DEBIT("debit", "Egresos"),
}

data class Movement(
    val id: String,
    val title: String,
    val merchant: String?,
    val amount: BigDecimal,
    val currency: String,
    val kind: MovementKind,
    val occurredAt: Instant,
    val status: String,
    val description: String,
)

data class MovementsPage(
    val items: List<Movement>,
    val page: Int,
    val totalItems: Int,
    val hasNextPage: Boolean,
) {
    companion object {
        fun empty(page: Int) = MovementsPage(emptyList(), page, 0, false)
    }
}

enum class ScheduledTransferStatus { PENDING, CANCELED }

data class ScheduledTransfer(
    val id: String,
    val destinationAlias: String,
    val amount: BigDecimal,
    val currency: String,
    val scheduledForUtc: Instant,
    val note: String?,
    val status: ScheduledTransferStatus,
)

data class CreateScheduledTransferInput(
    val destinationAlias: String,
    val amount: BigDecimal,
    val scheduledForUtc: Instant,
    val note: String?,
)

data class ScheduledTransfersPage(
    val items: List<ScheduledTransfer>,
    val page: Int,
    val totalItems: Int,
    val hasNextPage: Boolean,
) {
    companion object {
        fun empty(page: Int) = ScheduledTransfersPage(emptyList(), page, 0, false)
    }
}

data class HomeOverview(
    val greeting: String,
    val availableBalance: BigDecimal,
    val currency: String,
    val recentCount: Int,
)

data class Offer(val id: String, val title: String, val description: String)

data class Notification(val id: String, val title: String, val read: Boolean)

data class Insight(val category: String, val monthlyAmount: BigDecimal)

data class Preferences(val theme: String, val showAmounts: Boolean)
