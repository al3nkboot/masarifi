package com.midroid.masarifi.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.midroid.masarifi.R
import com.midroid.masarifi.app
import com.midroid.masarifi.data.Account
import com.midroid.masarifi.data.SettingsStore
import com.midroid.masarifi.ui.components.SectionTitle
import com.midroid.masarifi.ui.theme.MasarifiTheme
import com.midroid.masarifi.work.LocalizedRes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class WidgetKind { SPENDING, BILLS }

/**
 * Compose configuration screen shown by the launcher when a widget is added (and on
 * re-configure). The two subclasses bind it to one widget type via [kind].
 */
abstract class WidgetConfigActivity : ComponentActivity() {
    protected abstract val kind: WidgetKind

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocalizedRes.wrap(newBase, SettingsStore.language(newBase)))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val widgetId = intent?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        // Default result: backing out leaves the widget unplaced, as the launcher expects.
        setResult(RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return }

        enableEdgeToEdge()
        val app = applicationContext.app
        setContent {
            val settings by app.settings.state.collectAsState()
            var accounts by remember { mutableStateOf<List<Account>>(emptyList()) }
            LaunchedEffect(Unit) {
                accounts = withContext(Dispatchers.IO) {
                    app.repository.accountDao.all().filter { it.deletedAt == null }
                }
            }
            val initial = remember(widgetId) { WidgetPrefs.load(this@WidgetConfigActivity, widgetId) }
            MasarifiTheme(settings.theme) {
                WidgetConfigScreen(
                    kind = kind,
                    accounts = accounts,
                    initial = initial,
                    onCancel = { finish() },
                    onSave = { config ->
                        WidgetPrefs.save(this@WidgetConfigActivity, widgetId, config)
                        if (kind == WidgetKind.SPENDING) SpendingWidget.refresh(this@WidgetConfigActivity)
                        else BillsWidget.refresh(this@WidgetConfigActivity)
                        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
                        finish()
                    },
                )
            }
        }
    }
}

class SpendingWidgetConfigActivity : WidgetConfigActivity() {
    override val kind = WidgetKind.SPENDING
}

class BillsWidgetConfigActivity : WidgetConfigActivity() {
    override val kind = WidgetKind.BILLS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WidgetConfigScreen(
    kind: WidgetKind,
    accounts: List<Account>,
    initial: WidgetConfig,
    onCancel: () -> Unit,
    onSave: (WidgetConfig) -> Unit,
) {
    var accountId by remember { mutableStateOf(initial.accountId) }
    var period by remember { mutableStateOf(initial.period) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.widget_config_title)) },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState())) {
            SectionTitle(stringResource(R.string.widget_config_account))
            ChoiceRow(stringResource(R.string.widget_config_all_accounts), accountId == ALL_ACCOUNTS) { accountId = ALL_ACCOUNTS }
            accounts.forEach { account ->
                ChoiceRow(account.name, accountId == account.id) { accountId = account.id }
            }

            if (kind == WidgetKind.SPENDING) {
                SectionTitle(stringResource(R.string.widget_config_period))
                WidgetPeriod.values().forEach { p ->
                    ChoiceRow(periodLabel(p), period == p) { period = p }
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(onClick = { onSave(WidgetConfig(accountId, period)) }, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.save))
                }
                OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.cancel))
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ChoiceRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun periodLabel(period: WidgetPeriod): String = stringResource(
    when (period) {
        WidgetPeriod.FINANCIAL_MONTH -> R.string.spending_widget_month
        WidgetPeriod.THIS_MONTH -> R.string.widget_period_this
        WidgetPeriod.LAST_MONTH -> R.string.widget_period_last
    },
)
