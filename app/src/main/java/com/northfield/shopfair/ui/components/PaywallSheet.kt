package com.northfield.shopfair.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import com.northfield.shopfair.R
import com.northfield.shopfair.billing.BillingProductId
import com.northfield.shopfair.billing.EntitlementState
import com.northfield.shopfair.ui.theme.TabularNumberStyle

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun PaywallSheet(
    entitlement: EntitlementState,
    onSelectPlan: (BillingProductId) -> Unit,
    onRestore: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { testTagsAsResourceId = true }
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.paywall_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
            }
            Text(
                text = stringResource(R.string.paywall_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            BenefitRow(stringResource(R.string.paywall_feat_ai))
            BenefitRow(stringResource(R.string.paywall_feat_pdf))
            BenefitRow(stringResource(R.string.paywall_feat_sync))

            if (entitlement.hasPendingPurchase) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Text(
                        text = stringResource(R.string.paywall_pending_msg),
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }

            val yearlyPrice = entitlement.productPrices[BillingProductId.YEARLY.id]
                ?: BillingProductId.YEARLY.fallbackPrice
            val monthlyPrice = entitlement.productPrices[BillingProductId.MONTHLY.id]
                ?: BillingProductId.MONTHLY.fallbackPrice
            val lifetimePrice = entitlement.productPrices[BillingProductId.LIFETIME.id]
                ?: BillingProductId.LIFETIME.fallbackPrice

            Button(
                onClick = { onSelectPlan(BillingProductId.YEARLY) },
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("paywall_plan_yearly"),
            ) {
                Text(text = stringResource(R.string.paywall_plan_yearly))
                Spacer(modifier = Modifier.weight(1f))
                Text(text = yearlyPrice, style = TabularNumberStyle)
            }

            OutlinedButton(
                onClick = { onSelectPlan(BillingProductId.MONTHLY) },
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("paywall_plan_monthly"),
            ) {
                Text(text = stringResource(R.string.paywall_plan_monthly))
                Spacer(modifier = Modifier.weight(1f))
                Text(text = monthlyPrice, style = TabularNumberStyle)
            }

            OutlinedButton(
                onClick = { onSelectPlan(BillingProductId.LIFETIME) },
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("paywall_plan_lifetime"),
            ) {
                Text(text = stringResource(R.string.paywall_plan_lifetime))
                Spacer(modifier = Modifier.weight(1f))
                Text(text = lifetimePrice, style = TabularNumberStyle)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(
                    onClick = onRestore,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btn_paywall_restore"),
                ) {
                    Text(stringResource(R.string.settings_restore_purchases))
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btn_paywall_close"),
                ) {
                    Text(stringResource(R.string.action_close))
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun BenefitRow(label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.tertiary,
        )
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
    }
}
