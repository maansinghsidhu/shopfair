package com.northfield.shopfair

import android.content.Context
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.northfield.shopfair.data.local.UserPreferencesRepository
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class ShopFairUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun resetTierToFree() {
        runBlocking {
            val ctx = ApplicationProvider.getApplicationContext<Context>()
            UserPreferencesRepository(ctx).setTestProPreview(false)
        }
    }

    @Test
    fun `cold start displays workbench gauge and updates on rate and part tier changes`() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("dual_arc_gauge_canvas").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("FREE").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("dual_arc_gauge_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("top_tier_badge").assertTextContains("FREE")

        composeRule.onNodeWithTag("workbench_list").performScrollToNode(hasTestTag("rate_chip_105"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rate_chip_105").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("$105/hr").fetchSemanticsNodes().size >= 2
        }
        composeRule.onNodeWithTag("active_shop_rate_text").assertTextContains("$105/hr")

        composeRule.onNodeWithTag("workbench_list").performScrollToNode(hasTestTag("part_tier_aftermarket"))
        composeRule.onNodeWithTag("part_tier_aftermarket").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("workbench_list").performScrollToNode(hasTestTag("kpi_quoted_total"))
        composeRule.onNodeWithTag("kpi_quoted_total").assertIsDisplayed()
    }

    @Test
    fun `catalog search adds flat rate job and settings debug toggle unlocks pro scanner`() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("nav_catalog").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("nav_catalog").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("input_catalog_search").performTextInput("Alternator")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_add_job_elc_alternator").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("switch_debug_pro_preview"))
        composeRule.onNodeWithTag("switch_debug_pro_preview").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("PRO").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("top_tier_badge").assertTextContains("PRO")

        composeRule.onNodeWithTag("top_scan_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("btn_scan_sample").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_scan_sample")
            .performScrollTo()
            .assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("btn_scan_apply_quote").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_scan_apply_quote")
            .performScrollTo()
            .assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("dual_arc_gauge_canvas").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("dual_arc_gauge_canvas").assertIsDisplayed()
    }
}
