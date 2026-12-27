package com.northfield.shopfair

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.northfield.shopfair.billing.AppTier
import com.northfield.shopfair.billing.EntitlementRepository
import com.northfield.shopfair.billing.PlayBillingManager
import com.northfield.shopfair.data.local.UserPreferencesRepository
import com.northfield.shopfair.data.remote.EstimateAiScanner
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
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

        assertEquals(AppTier.FREE, repo.state.value.tier)

        repo.setTestProPreview(true)
        val proState = withTimeout(5_000) {
            repo.state.first { it.tier == AppTier.PRO }
        }
        assertEquals(AppTier.PRO, proState.tier)

        repo.setTestProPreview(false)
        val freeState = withTimeout(5_000) {
            repo.state.first { it.tier == AppTier.FREE }
        }
        assertEquals(AppTier.FREE, freeState.tier)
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
