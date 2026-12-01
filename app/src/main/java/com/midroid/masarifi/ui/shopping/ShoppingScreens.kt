package com.midroid.masarifi.ui.shopping

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.midroid.masarifi.R
import com.midroid.masarifi.data.AccountGroup
import com.midroid.masarifi.data.AppSettings
import com.midroid.masarifi.data.Category
import com.midroid.masarifi.data.ShoppingItem
import com.midroid.masarifi.data.ShoppingList
import com.midroid.masarifi.data.ShoppingTotals
import com.midroid.masarifi.data.TxnType
import com.midroid.masarifi.ui.AppViewModel
import com.midroid.masarifi.ui.Fmt
import com.midroid.masarifi.ui.Route
import com.midroid.masarifi.ui.components.ConfirmDialog
import com.midroid.masarifi.ui.components.EmptyState
import com.midroid.masarifi.ui.theme.AppTheme
import com.midroid.masarifi.util.Money
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingListsScreen(vm: AppViewModel, navigate: (Route) -> Unit, onBack: () -> Unit) {
    val lists by vm.shoppingLists.collectAsStateWithLifecycle()
    var creating by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<ShoppingList?>(null) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.shopping_lists)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { creating = true }) { Icon(Icons.Filled.Add, stringResource(R.string.shopping_list_add)) }
        },
    ) { padding ->
        if (lists.isEmpty()) {
            EmptyState(stringResource(R.string.shopping_empty), Modifier.padding(padding))
        } else {
            LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize().testTag("shopping_lists"),
                contentPadding = PaddingValues(bottom = 96.dp),
            ) {
                items(lists, key = { it.id }) { list ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).clickable { navigate(Route.ShoppingList(list.id)) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    ) {
                        ListItem(
                            colors = androidx.compose.material3.ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                            headlineContent = { Text(list.name) },
                            trailingContent = {
                                IconButton(onClick = { deleting = list }) { Icon(Icons.Filled.Delete, stringResource(R.string.delete)) }
                            },
                        )
                    }
                }
            }
        }
    }
    if (creating) {
        ShoppingListDialog(onDismiss = { creating = false }) { name -> vm.saveShoppingList(ShoppingList(name = name)); creating = false }
    }
    deleting?.let { list ->
        ConfirmDialog(
            title = stringResource(R.string.shopping_list_delete_title),
            text = stringResource(R.string.shopping_list_delete_text, list.name),
            confirm = stringResource(R.string.delete),
            onConfirm = { vm.deleteShoppingList(list); deleting = null },
            onDismiss = { deleting = null },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingListScreen(vm: AppViewModel, listId: Long, onBack: () -> Unit, snackbar: SnackbarHostState) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val lists by vm.shoppingLists.collectAsStateWithLifecycle()
    val list = lists.firstOrNull { it.id == listId }
    val itemsFlow = remember(listId) { vm.shoppingItems(listId) }
    val items by itemsFlow.collectAsStateWithLifecycle(emptyList())
    val accounts by vm.accounts.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf<ShoppingItem?>(null) }
    var deleting by remember { mutableStateOf<ShoppingItem?>(null) }
    var saving by remember { mutableStateOf(false) }
    val total = ShoppingTotals.expense(items)
    val nextOrder = (items.maxOfOrNull { it.sortOrder } ?: -1) + 1
    val nothingToSave = stringResource(R.string.shopping_nothing_to_save)

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(list?.name ?: stringResource(R.string.shopping_lists)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { editing = ShoppingItem(listId = listId, name = "", sortOrder = nextOrder) }) {
                Icon(Icons.Filled.Add, stringResource(R.string.shopping_item_add))
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().testTag("shopping_list")) {
            if (items.isEmpty()) {
                EmptyState(stringResource(R.string.shopping_list_empty), Modifier.weight(1f))
            } else {
                LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 96.dp)) {
                    items(items, key = { it.id }) { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = item.checked, onCheckedChange = { vm.saveShoppingItem(item.copy(checked = it)) })
                            Text(
                                item.name,
                                modifier = Modifier.weight(1f),
                                textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None,
                            )
                            item.price?.let {
                                Text(Fmt.money(it, s), color = AppTheme.colors.muted, modifier = Modifier.padding(horizontal = 8.dp))
                            }
                            IconButton(onClick = { editing = item }) { Icon(Icons.Filled.Edit, stringResource(R.string.edit_mode)) }
                            IconButton(onClick = { deleting = item }) { Icon(Icons.Filled.Delete, stringResource(R.string.delete)) }
                        }
                    }
                }
            }
            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.shopping_total), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(Fmt.money(total, s), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
            Button(
                onClick = {
                    if (total <= 0) scope.launch { snackbar.showSnackbar(nothingToSave) }
                    else saving = true
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("shopping_save_expense"),
            ) { Text(stringResource(R.string.shopping_save_expense)) }
            Spacer(Modifier.height(16.dp))
        }
    }

    editing?.let { item ->
        ShoppingItemDialog(initial = item, s = s, onDismiss = { editing = null }) { vm.saveShoppingItem(it); editing = null }
    }
    deleting?.let { item ->
        ConfirmDialog(
            title = stringResource(R.string.shopping_item_delete_title),
            text = item.name,
            confirm = stringResource(R.string.delete),
            onConfirm = { vm.deleteShoppingItem(item); deleting = null },
            onDismiss = { deleting = null },
        )
    }
    if (saving) {
        SaveExpenseDialog(
            total = total,
            s = s,
            categories = categories.filter { it.type == TxnType.EXPENSE },
            accounts = accounts,
            onDismiss = { saving = false },
        ) { categoryId, accountId ->
            list?.let { vm.saveShoppingAsExpense(it, categoryId, accountId) }
            saving = false
        }
    }
}

@Composable
private fun ShoppingListDialog(onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.shopping_list_add)) },
        text = {
            OutlinedTextField(
                name, { name = it },
                label = { Text(stringResource(R.string.shopping_list_name)) },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = { onSave(name.trim()) }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun ShoppingItemDialog(initial: ShoppingItem, s: AppSettings, onDismiss: () -> Unit, onSave: (ShoppingItem) -> Unit) {
    var name by remember { mutableStateOf(initial.name) }
    var price by remember { mutableStateOf(initial.price?.let { Money.toInput(it, s.currencyInfo) } ?: "") }
    val parsed = if (price.isBlank()) null else Money.parse(price)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initial.id == 0L) R.string.shopping_item_add else R.string.shopping_item_edit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    name, { name = it },
                    label = { Text(stringResource(R.string.shopping_item_name)) },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    price, { price = it },
                    label = { Text(stringResource(R.string.shopping_item_price)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && (price.isBlank() || parsed != null),
                onClick = { onSave(initial.copy(name = name.trim(), price = parsed)) },
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun SaveExpenseDialog(
    total: Long,
    s: AppSettings,
    categories: List<Category>,
    accounts: List<com.midroid.masarifi.data.Account>,
    onDismiss: () -> Unit,
    onSave: (Long?, Long) -> Unit,
) {
    var categoryId by remember { mutableStateOf(categories.firstOrNull()?.id) }
    var accountId by remember {
        mutableStateOf((accounts.firstOrNull { it.groupType == AccountGroup.CASH } ?: accounts.firstOrNull())?.id)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.shopping_save_expense)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(Fmt.money(total, s), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.shopping_pick_category), style = MaterialTheme.typography.labelLarge)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    categories.forEach { c ->
                        FilterChip(
                            selected = categoryId == c.id,
                            onClick = { categoryId = c.id },
                            label = { Text(c.name(s.arabic)) },
                            modifier = Modifier.padding(end = 6.dp),
                        )
                    }
                }
                Text(stringResource(R.string.shopping_pick_account), style = MaterialTheme.typography.labelLarge)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    accounts.forEach { a ->
                        FilterChip(
                            selected = accountId == a.id,
                            onClick = { accountId = a.id },
                            label = { Text(a.name) },
                            modifier = Modifier.padding(end = 6.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = accountId != null && (categories.isEmpty() || categoryId != null),
                onClick = { accountId?.let { onSave(categoryId, it) } },
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
