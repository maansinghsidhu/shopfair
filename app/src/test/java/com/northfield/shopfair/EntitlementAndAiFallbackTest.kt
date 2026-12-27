package com.northfield.shopfair

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import com.northfield.shopfair.billing.AppTier
import com.northfield.shopfair.billing.EntitlementRepository
import com.northfield.shopfair.billing.PlayBillingManager
import com.northfield.shopfair.data.local.UserPreferencesRepository
import com.northfield.shopfair.data.remote.EstimateAiScanner
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class EntitlementAndAiFallbackTest {

    @Test
    fun `entitlement switches between FREE and PRO via test preview`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = UserPreferencesRepository(context)
        val billing = PlayBillingManager(context)
        val repo = EntitlementRepository(billing, prefs, backgroundScope)

        repo.state.test {
            val initial = awaitItem()
            assertEquals(AppTier.FREE, initial.tier)

            repo.setTestProPreview(true)
            val proState = awaitItem()
            assertEquals(AppTier.PRO, proState.tier)

            repo.setTestProPreview(false)
            val backToFree = awaitItem()
            assertEquals(AppTier.FREE, backToFree.tier)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `ai scanner returns structured deterministic fallback when offline`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scanner = EstimateAiScanner(context)

        val parsed = scanner.scanEstimateText("Front Brake Pads: 1.8 hrs $195\nAlternator: 2.2 hrs $410")
        assertTrue(parsed.isOfflinePreview)
        assertEquals(2, parsed.lines.size)

        val estimate = scanner.toRepairEstimate(parsed)
        assertEquals(2, estimate.lines.size)
        assertTrue(estimate.lines.first().laborHoursCharged > 1.0)
    }
}
