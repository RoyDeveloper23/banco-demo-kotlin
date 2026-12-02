package com.bancodemo.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bancodemo.app.domain.Movement
import com.bancodemo.app.domain.MovementKind
import com.bancodemo.app.ui.movements.MovementDetailContent
import com.bancodemo.app.ui.theme.BancoDemoTheme
import com.bancodemo.app.ui.transfers.SCHEDULED_TRANSFERS_PLACEHOLDER
import com.bancodemo.app.ui.transfers.ScheduledTransfersPlaceholderScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.math.BigDecimal
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class ScreensSmokeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun scheduledTransfers_showsPlaceholder() {
        composeRule.setContent { BancoDemoTheme { ScheduledTransfersPlaceholderScreen() } }

        composeRule.onNodeWithText(SCHEDULED_TRANSFERS_PLACEHOLDER).assertIsDisplayed()
    }

    @Test
    fun movementDetail_showsMerchant() {
        val movement = Movement(
            id = "mov-0001",
            title = "Compra de prueba",
            merchant = "Farmacia Demo",
            amount = BigDecimal("-24.35"),
            currency = "USD",
            kind = MovementKind.DEBIT,
            occurredAt = Instant.parse("2026-11-15T14:35:00Z"),
            status = "posted",
            description = "Transacción sintética de demostración",
        )

        composeRule.setContent { BancoDemoTheme { MovementDetailContent(movement) } }

        composeRule.onNodeWithText("Farmacia Demo").assertIsDisplayed()
        composeRule.onNodeWithText("-$24.35").assertIsDisplayed()
    }
}
