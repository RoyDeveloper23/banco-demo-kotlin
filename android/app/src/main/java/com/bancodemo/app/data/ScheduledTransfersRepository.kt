package com.bancodemo.app.data

import com.bancodemo.app.data.remote.BancoDemoApi
import com.bancodemo.app.domain.CreateScheduledTransferInput
import com.bancodemo.app.domain.ScheduledTransfer
import com.bancodemo.app.domain.ScheduledTransfersPage

interface ScheduledTransfersRepository {
    suspend fun getScheduledTransfers(
        page: Int,
        pageSize: Int = DEFAULT_PAGE_SIZE,
        status: String = "all",
    ): ScheduledTransfersPage

    suspend fun getScheduledTransfer(id: String): ScheduledTransfer
    suspend fun createScheduledTransfer(input: CreateScheduledTransferInput): ScheduledTransfer
    suspend fun cancelScheduledTransfer(id: String): ScheduledTransfer

    companion object {
        const val DEFAULT_PAGE_SIZE = 20
    }
}

class DefaultScheduledTransfersRepository(private val api: BancoDemoApi) : ScheduledTransfersRepository {

    override suspend fun getScheduledTransfers(
        page: Int,
        pageSize: Int,
        status: String,
    ): ScheduledTransfersPage =
            apiCall {
                api.getScheduledTransfers(page = page, pageSize = pageSize, status = status)
                    .toScheduledTransfersPage()
            }

    override suspend fun getScheduledTransfer(id: String): ScheduledTransfer =
        apiCall { api.getScheduledTransfer(id).toDomain() }

    override suspend fun createScheduledTransfer(input: CreateScheduledTransferInput): ScheduledTransfer =
        apiCall { api.createScheduledTransfer(input.toDto()).toDomain() }

    override suspend fun cancelScheduledTransfer(id: String): ScheduledTransfer =
        apiCall { api.cancelScheduledTransfer(id).toDomain() }
}
