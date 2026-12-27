package com.northfield.shopfair

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.northfield.shopfair.ui.AppDestination
import com.northfield.shopfair.ui.ShopFairAppRoot
import com.northfield.shopfair.ui.ShopFairViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: ShopFairViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        handleIncomingIntent(intent)
        setContent {
            ShopFairAppRoot(viewModel = viewModel)
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onResume()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            ACTION_OPEN_ESTIMATE -> {
                val id = intent.getStringExtra(EXTRA_ESTIMATE_ID)
                if (!id.isNullOrBlank()) {
                    viewModel.selectEstimate(id)
                }
                viewModel.navigateTo(AppDestination.WORKBENCH)
            }
            ACTION_CHECK_BRAKE_QUOTE -> viewModel.loadBrakeCheckPreset()
            ACTION_SCAN_ESTIMATE -> viewModel.openScanner(requireProGate = false)
            ACTION_FLAT_RATE_LOOKUP -> viewModel.navigateTo(AppDestination.CATALOG)
            Intent.ACTION_SEND -> {
                val streamUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                if (streamUri != null) {
                    viewModel.scanSharedOrPickedUri(streamUri)
                }
            }
        }
    }

    companion object {
        const val ACTION_OPEN_ESTIMATE = "com.northfield.shopfair.ACTION_OPEN_ESTIMATE"
        const val EXTRA_ESTIMATE_ID = "estimate_id"
        const val ACTION_CHECK_BRAKE_QUOTE = "com.northfield.shopfair.ACTION_CHECK_BRAKE_QUOTE"
        const val ACTION_SCAN_ESTIMATE = "com.northfield.shopfair.ACTION_SCAN_ESTIMATE"
        const val ACTION_FLAT_RATE_LOOKUP = "com.northfield.shopfair.ACTION_FLAT_RATE_LOOKUP"
    }
}
