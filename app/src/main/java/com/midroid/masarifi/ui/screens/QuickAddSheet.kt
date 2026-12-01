package com.midroid.masarifi.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.midroid.masarifi.R
import com.midroid.masarifi.analysis.QuickAddParser
import com.midroid.masarifi.data.Defaults
import com.midroid.masarifi.data.Txn
import com.midroid.masarifi.data.TxnType
import com.midroid.masarifi.ui.AppViewModel
import com.midroid.masarifi.ui.Fmt
import com.midroid.masarifi.ui.icon
import com.midroid.masarifi.ui.theme.AppTheme

/** One-sentence quick add ("صرفت 250 قهوة" / "spent 20 coffee"); fully on-device, saves with the existing repo path. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddSheet(vm: AppViewModel, onDismiss: () -> Unit) {
    val categories by vm.categories.collectAsStateWithLifecycle()
    val accounts by vm.accounts.collectAsStateWithLifecycle()
    val s by vm.settings.collectAsStateWithLifecycle()

    var text by rememberSaveable { mutableStateOf("") }
    var categoryId by remember { mutableStateOf<Long?>(null) }
    var categoryMenu by remember { mutableStateOf(false) }
    val parsed = remember(text, categories) { QuickAddParser.parse(text, categories) }
    LaunchedEffect(parsed) { categoryId = parsed?.categoryId }

    val account = accounts.firstOrNull { it.uuid == Defaults.CASH_ACCOUNT_UUID } ?: accounts.firstOrNull()
    val canSave = parsed != null && parsed.amount > 0 && account != null
    val category = categories.firstOrNull { it.id == categoryId }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("quick_add_sheet"),
        ) {
            Text(stringResource(R.string.quick_add), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                label = { Text(stringResource(R.string.quick_add_hint)) },
                modifier = Modifier.fillMaxWidth().testTag("quick_add_input"),
            )
            Spacer(Modifier.height(12.dp))
            if (parsed != null) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(Fmt.money(parsed.amount, s), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                    Text(
                        stringResource(if (parsed.type == TxnType.INCOME) R.string.income else R.string.expense),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (parsed.type == TxnType.INCOME) AppTheme.colors.income else AppTheme.colors.expense,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Box {
                    TextButton(onClick = { categoryMenu = true }, enabled = categories.isNotEmpty()) {
                        Text(
                            category?.let { it.icon + " " + it.name(s.arabic) }
                                ?: stringResource(R.string.no_category),
                        )
                    }
                    DropdownMenu(expanded = categoryMenu, onDismissRequest = { categoryMenu = false }) {
                        categories.filter { it.type == parsed.type }.forEach { c ->
                            DropdownMenuItem(
                                text = { Text(c.icon + " " + c.name(s.arabic)) },
                                onClick = { categoryId = c.id; categoryMenu = false },
                            )
                        }
                    }
                }
                if (parsed.note.isNotBlank()) {
                    Text(
                        stringResource(R.string.note) + ": " + parsed.note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppTheme.colors.muted,
                    )
                }
            } else if (text.isNotBlank()) {
                Text(
                    stringResource(R.string.quick_add_unrecognized),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        val p = parsed ?: return@Button
                        val acc = account ?: return@Button
                        vm.saveTxn(
                            Txn(
                                type = p.type,
                                amount = p.amount,
                                accountId = acc.id,
                                categoryId = categoryId,
                                note = p.note,
                                dateTime = System.currentTimeMillis(),
                            ),
                            null,
                        )
                        text = ""
                        onDismiss()
                    },
                    enabled = canSave,
                    modifier = Modifier.testTag("quick_add_save"),
                ) { Text(stringResource(R.string.save)) }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
