package com.midroid.masarifi.ui.trips

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.midroid.masarifi.R
import com.midroid.masarifi.data.AppSettings
import com.midroid.masarifi.data.Trip
import com.midroid.masarifi.data.TripBudgets
import com.midroid.masarifi.data.Txn
import com.midroid.masarifi.data.TxnType
import com.midroid.masarifi.ui.AppViewModel
import com.midroid.masarifi.ui.Fmt
import com.midroid.masarifi.ui.components.ConfirmDialog
import com.midroid.masarifi.ui.components.EmptyState
import com.midroid.masarifi.ui.theme.AppTheme
import com.midroid.masarifi.util.Money

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripsScreen(vm: AppViewModel, onBack: () -> Unit) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val trips by vm.trips.collectAsStateWithLifecycle()
    val txns by vm.txns.collectAsStateWithLifecycle()
    var creating by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Trip?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.trip_budgets)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { creating = true }) {
                Icon(Icons.Filled.Add, stringResource(R.string.trip_add))
            }
        },
    ) { padding ->
        if (trips.isEmpty()) {
            EmptyState(stringResource(R.string.trip_empty), Modifier.padding(padding).testTag("trips"))
        } else {
            LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize().testTag("trips"),
                contentPadding = PaddingValues(bottom = 96.dp),
            ) {
                items(trips, key = { it.id }) { trip ->
                    val expenses = txns.filter { it.tripId == trip.id && it.type == TxnType.EXPENSE }
                    TripCard(trip, expenses, s, onDelete = { deleting = trip })
                }
            }
        }
    }
    if (creating) TripDialog(s, onDismiss = { creating = false }) { name, budget ->
        vm.saveTrip(Trip(name = name, budget = budget))
        creating = false
    }
    deleting?.let { trip ->
        ConfirmDialog(
            stringResource(R.string.trip_delete_title),
            stringResource(R.string.trip_delete_text, trip.name),
            stringResource(R.string.delete),
            onConfirm = { vm.deleteTrip(trip) },
            onDismiss = { deleting = null },
        )
    }
}

@Composable
private fun TripCard(trip: Trip, expenses: List<Txn>, s: AppSettings, onDelete: () -> Unit) {
    val spent = TripBudgets.spent(trip.id, expenses)
    val remaining = TripBudgets.remaining(trip.budget, spent)
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).testTag("trip_card"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row {
                Text(trip.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                IconButton(onClick = onDelete, modifier = Modifier.height(32.dp)) {
                    Icon(Icons.Filled.Delete, stringResource(R.string.delete), modifier = Modifier.height(18.dp))
                }
            }
            Text(
                stringResource(R.string.trip_budget) + ": " + Fmt.money(trip.budget, s),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                stringResource(R.string.trip_spent) + ": " + Fmt.money(spent, s),
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text(
                    stringResource(if (remaining < 0) R.string.trip_over else R.string.trip_remaining) + ": " + Fmt.money(remaining, s),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (remaining < 0) AppTheme.colors.expense else AppTheme.colors.income,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.trip_linked_expenses), style = MaterialTheme.typography.labelLarge)
            if (expenses.isEmpty()) {
                Text(stringResource(R.string.trip_no_expenses), color = AppTheme.colors.muted, style = MaterialTheme.typography.bodySmall)
            } else {
                expenses.forEach { t ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).testTag("trip_expense"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(Fmt.dateLabel(t.dateTime, s.arabic), color = AppTheme.colors.muted, style = MaterialTheme.typography.bodySmall)
                        Text(t.note.ifBlank { t.description }, modifier = Modifier.weight(1f), maxLines = 1, style = MaterialTheme.typography.bodySmall)
                        Text(Fmt.money(t.amount, s, withSymbol = false), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun TripDialog(s: AppSettings, onDismiss: () -> Unit, onSave: (String, Long) -> Unit) {
    var name by remember { mutableStateOf("") }
    var budgetText by remember { mutableStateOf("") }
    val budget = Money.parse(budgetText)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.trip_add)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    name, { name = it }, label = { Text(stringResource(R.string.trip_name)) },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    budgetText, { budgetText = it }, label = { Text(stringResource(R.string.trip_budget)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    suffix = { Text(s.currencyInfo.symbol(s.arabic)) },
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && budget != null && budget > 0,
                onClick = { onSave(name.trim(), budget ?: 0L) },
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
