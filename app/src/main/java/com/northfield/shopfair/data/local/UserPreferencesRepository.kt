package com.northfield.shopfair.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.northfield.shopfair.domain.RegionalRateProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private val Context.shopFairDataStore: DataStore<Preferences> by preferencesDataStore(name = "shopfair_prefs")

data class UserPreferences(
    val defaultShopRate: Double = 145.0,
    val regionalProfile: RegionalRateProfile = RegionalRateProfile.INDEPENDENT,
    val defaultSuppliesPercent: Double = 6.0,
    val useDynamicColor: Boolean = false,
    val testProPreview: Boolean = false,
    val lastSelectedEstimateId: String = "",
    val widgetActiveVehicle: String = "2019 Honda Accord EX-L",
    val widgetGrandTotal: Double = 0.0,
    val widgetFairnessScore: Int = 78,
    val widgetPotentialSavings: Double = 0.0,
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val DEFAULT_SHOP_RATE = doublePreferencesKey("default_shop_rate")
        val REGIONAL_PROFILE = stringPreferencesKey("regional_profile")
        val DEFAULT_SUPPLIES_PERCENT = doublePreferencesKey("default_supplies_percent")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val TEST_PRO_PREVIEW = booleanPreferencesKey("test_pro_preview")
        val LAST_ESTIMATE_ID = stringPreferencesKey("last_estimate_id")
        val WIDGET_VEHICLE = stringPreferencesKey("widget_vehicle")
        val WIDGET_TOTAL = doublePreferencesKey("widget_total")
        val WIDGET_SCORE = doublePreferencesKey("widget_score")
        val WIDGET_SAVINGS = doublePreferencesKey("widget_savings")
    }

    val preferencesFlow: Flow<UserPreferences> = context.shopFairDataStore.data.map { prefs ->
        val profile = RegionalRateProfile.entries.firstOrNull {
            it.name == prefs[Keys.REGIONAL_PROFILE]
        } ?: RegionalRateProfile.INDEPENDENT
        UserPreferences(
            defaultShopRate = prefs[Keys.DEFAULT_SHOP_RATE] ?: 145.0,
            regionalProfile = profile,
            defaultSuppliesPercent = prefs[Keys.DEFAULT_SUPPLIES_PERCENT] ?: 6.0,
            useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: false,
            testProPreview = prefs[Keys.TEST_PRO_PREVIEW] ?: false,
            lastSelectedEstimateId = prefs[Keys.LAST_ESTIMATE_ID] ?: "",
            widgetActiveVehicle = prefs[Keys.WIDGET_VEHICLE] ?: "2019 Honda Accord EX-L",
            widgetGrandTotal = prefs[Keys.WIDGET_TOTAL] ?: 0.0,
            widgetFairnessScore = (prefs[Keys.WIDGET_SCORE] ?: 78.0).toInt(),
            widgetPotentialSavings = prefs[Keys.WIDGET_SAVINGS] ?: 0.0,
        )
    }

    suspend fun getSnapshot(): UserPreferences = withContext(Dispatchers.IO) {
        preferencesFlow.first()
    }

    suspend fun setDefaultShopRate(rate: Double) = withContext(Dispatchers.IO) {
        context.shopFairDataStore.edit { it[Keys.DEFAULT_SHOP_RATE] = rate.coerceIn(40.0, 450.0) }
    }

    suspend fun setRegionalProfile(profile: RegionalRateProfile) = withContext(Dispatchers.IO) {
        context.shopFairDataStore.edit {
            it[Keys.REGIONAL_PROFILE] = profile.name
            it[Keys.DEFAULT_SHOP_RATE] = profile.defaultRate
        }
    }

    suspend fun setDefaultSuppliesPercent(percent: Double) = withContext(Dispatchers.IO) {
        context.shopFairDataStore.edit { it[Keys.DEFAULT_SUPPLIES_PERCENT] = percent.coerceIn(0.0, 35.0) }
    }

    suspend fun setUseDynamicColor(enabled: Boolean) = withContext(Dispatchers.IO) {
        context.shopFairDataStore.edit { it[Keys.USE_DYNAMIC_COLOR] = enabled }
    }

    suspend fun setTestProPreview(enabled: Boolean) = withContext(Dispatchers.IO) {
        context.shopFairDataStore.edit { it[Keys.TEST_PRO_PREVIEW] = enabled }
    }

    suspend fun setLastSelectedEstimateId(id: String) = withContext(Dispatchers.IO) {
        context.shopFairDataStore.edit { it[Keys.LAST_ESTIMATE_ID] = id }
    }

    suspend fun updateWidgetSnapshot(
        vehicleLabel: String,
        grandTotal: Double,
        fairnessScore: Int,
        potentialSavings: Double,
    ) = withContext(Dispatchers.IO) {
        context.shopFairDataStore.edit {
            it[Keys.WIDGET_VEHICLE] = vehicleLabel
            it[Keys.WIDGET_TOTAL] = grandTotal
            it[Keys.WIDGET_SCORE] = fairnessScore.toDouble()
            it[Keys.WIDGET_SAVINGS] = potentialSavings
        }
    }
}
