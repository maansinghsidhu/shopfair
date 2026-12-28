package com.northfield.shopfair.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.northfield.shopfair.R
import com.northfield.shopfair.domain.FlatRateCatalog
import com.northfield.shopfair.domain.FlatRateJob
import com.northfield.shopfair.domain.JobCategory
import com.northfield.shopfair.ui.theme.TabularNumberStyle

@Composable
fun CatalogScreen(
    onAddJobToEstimate: (FlatRateJob) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var selectedCategoryName by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedCategory = selectedCategoryName?.let { name ->
        JobCategory.entries.firstOrNull { it.name == name }
    }

    val filteredJobs = remember(query, selectedCategory) {
        val q = query.trim().lowercase()
        FlatRateCatalog.jobs.filter { job ->
            val catOk = selectedCategory == null || job.category == selectedCategory
            val queryOk = q.isEmpty() ||
                job.name.lowercase().contains(q) ||
                job.keywords.any { it.contains(q) }
            catOk && queryOk
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.padding(top = 12.dp)) {
            Text(
                text = stringResource(R.string.catalog_title),
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = stringResource(R.string.catalog_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_catalog_search"),
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            placeholder = { Text(stringResource(R.string.catalog_search_hint)) },
            singleLine = true,
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategoryName = null },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    label = { Text(stringResource(R.string.catalog_all_categories)) },
                )
            }
            items(JobCategory.entries) { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategoryName = if (selectedCategory == cat) null else cat.name },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    label = { Text(categoryLabel(cat)) },
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(filteredJobs, key = { it.id }) { job ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = job.name,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = stringResource(
                                        R.string.catalog_hours_fmt,
                                        job.standardHoursLow,
                                        job.standardHoursHigh,
                                    ),
                                    style = TabularNumberStyle.copy(fontSize = 12.sp),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                if (job.oemPartTypicalHigh > 0.0) {
                                    Text(
                                        text = stringResource(
                                            R.string.catalog_oem_parts_fmt,
                                            job.oemPartTypicalLow,
                                            job.oemPartTypicalHigh,
                                        ),
                                        style = TabularNumberStyle.copy(fontSize = 12.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        Button(
                            onClick = { onAddJobToEstimate(job) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("btn_add_job_${job.id}"),
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Text(stringResource(R.string.catalog_add_to_quote))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun categoryLabel(category: JobCategory): String {
    return when (category) {
        JobCategory.BRAKES -> stringResource(R.string.cat_brakes)
        JobCategory.ENGINE_TIMING -> stringResource(R.string.cat_engine_timing)
        JobCategory.ELECTRICAL -> stringResource(R.string.cat_electrical)
        JobCategory.SUSPENSION -> stringResource(R.string.cat_suspension)
        JobCategory.COOLING_AC -> stringResource(R.string.cat_cooling_ac)
        JobCategory.DRIVETRAIN -> stringResource(R.string.cat_drivetrain)
        JobCategory.EXHAUST_FUEL -> stringResource(R.string.cat_exhaust_fuel)
        JobCategory.MAINTENANCE -> stringResource(R.string.cat_maintenance)
    }
}
