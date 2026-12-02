package com.bancodemo.app.data

import com.bancodemo.app.data.remote.AccountSummaryDto
import com.bancodemo.app.data.remote.CreateScheduledTransferRequestDto
import com.bancodemo.app.data.remote.MovementDto
import com.bancodemo.app.data.remote.PagedResponseDto
import com.bancodemo.app.data.remote.ScheduledTransferDto
import com.bancodemo.app.domain.AccountSummary
import com.bancodemo.app.domain.CreateScheduledTransferInput
import com.bancodemo.app.domain.Movement
import com.bancodemo.app.domain.MovementKind
import com.bancodemo.app.domain.MovementsPage
import com.bancodemo.app.domain.ScheduledTransfer
import com.bancodemo.app.domain.ScheduledTransferStatus
import com.bancodemo.app.domain.ScheduledTransfersPage
import java.math.BigDecimal
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val scheduledTransferDateFormatter =
    DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'").withZone(ZoneOffset.UTC)

fun AccountSummaryDto.toDomain() = AccountSummary(
    accountId = accountId,
    alias = accountAlias,
    currency = currency,
    availableBalance = BigDecimal(availableBalance),
    lastUpdated = Instant.parse(lastUpdatedUtc),
)

fun MovementDto.toDomain() = Movement(
    id = id,
    title = title,
    merchant = merchant,
    amount = BigDecimal(amount),
    currency = currency,
    kind = if (kind == "credit") MovementKind.CREDIT else MovementKind.DEBIT,
    occurredAt = Instant.parse(occurredAtUtc),
    status = status,
    description = description,
)

fun PagedResponseDto<MovementDto>.toDomain() = MovementsPage(
    items = items.map { it.toDomain() },
    page = page,
    totalItems = totalItems,
    hasNextPage = hasNextPage,
)

fun ScheduledTransferDto.toDomain() = ScheduledTransfer(
    id = id,
    destinationAlias = destinationAlias,
    amount = BigDecimal(amount),
    currency = currency,
    scheduledForUtc = Instant.parse(scheduledForUtc),
    note = note,
    status = when (status) {
        "pending" -> ScheduledTransferStatus.PENDING
        "canceled" -> ScheduledTransferStatus.CANCELED
        else -> throw IllegalArgumentException("Estado de transferencia desconocido: $status")
    },
)

fun CreateScheduledTransferInput.toDto() = CreateScheduledTransferRequestDto(
    destinationAlias = destinationAlias,
    amount = amount.toPlainString(),
    currency = "USD",
    scheduledForUtc = scheduledTransferDateFormatter.format(scheduledForUtc),
    note = note,
)

fun PagedResponseDto<ScheduledTransferDto>.toScheduledTransfersPage() = ScheduledTransfersPage(
    items = items.map { it.toDomain() },
    page = page,
    totalItems = totalItems,
    hasNextPage = hasNextPage,
)
