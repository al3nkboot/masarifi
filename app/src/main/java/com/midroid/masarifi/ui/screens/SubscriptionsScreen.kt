package com.midroid.masarifi.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.midroid.masarifi.R
import com.midroid.masarifi.analysis.SubscriptionInference
import com.midroid.masarifi.data.AppSettings
import com.midroid.masarifi.ui.AppViewModel
import com.midroid.masarifi.ui.Fmt
import com.midroid.masarifi.ui.components.Chip
import com.midroid.masarifi.ui.components.EmptyState
import com.midroid.masarifi.ui.components.SummaryCard
import com.midroid.masarifi.ui.theme.AppTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionsScreen(vm: AppViewModel, onBack: () -> Unit) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val subscriptions by vm.subscriptions.collectAsStateWithLifecycle()
    val total = subscriptions.sumOf { it.yearlyCost }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.subscriptions)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
                },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().testTag("subscriptions")) {
            if (subscriptions.isEmpty()) {
                EmptyState(stringResource(R.string.subs_empty))
            } else {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
                    item {
                        SummaryCard(
                            listOf(
                                Triple(
                                    stringResource(R.string.subs_total_yearly),
                                    Fmt.money(total, s, false),
                                    MaterialTheme.colorScheme.primary,
                                ),
                            ),
                            footer = if (s.arabic) s.currencyInfo.nameAr else s.currencyInfo.nameEn,
                        )
                    }
                    items(subscriptions, key = { it.name }) { sub -> SubscriptionCard(sub, s) }
                }
            }
        }
    }
}

@Composable
private fun SubscriptionCard(sub: SubscriptionInference.Subscription, s: AppSettings) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(sub.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(intervalLabel(sub.interval), style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.muted)
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    stringResource(R.string.subs_yearly_cost, Fmt.money(sub.yearlyCost, s)),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (sub.risen) {
                    Chip(stringResource(R.string.subs_rise_badge), bg = AppTheme.colors.warning.copy(alpha = 0.22f))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.subs_rise_text, Fmt.money(sub.previousAmount, s), Fmt.money(sub.latestAmount, s)),
                        style = MaterialTheme.typography.bodySmall,
                        color = AppTheme.colors.warning,
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    stringResource(R.string.subs_last_charge, Fmt.dateLabel(sub.lastDate, s.arabic)),
                    style = MaterialTheme.typography.bodySmall,
                    color = AppTheme.colors.muted,
                )
            }
        }
    }
}

@Composable
private fun intervalLabel(interval: Int) = stringResource(
    when (interval) {
        SubscriptionInference.WEEKLY -> R.string.subs_interval_weekly
        SubscriptionInference.YEARLY -> R.string.subs_interval_yearly
        else -> R.string.subs_interval_monthly
    },
)
