package com.midroid.masarifi.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.midroid.masarifi.R
import com.midroid.masarifi.data.TxnType
import com.midroid.masarifi.ui.AppViewModel
import com.midroid.masarifi.ui.icon
import com.midroid.masarifi.ui.screens.PickerSheet
import java.util.Locale

/** Multi-select state for transaction lists (long-press to start, tap to toggle). */
@Stable
class TxnSelection {
    var ids by mutableStateOf<Set<Long>>(emptySet())
        private set
    var confirmDelete by mutableStateOf(false)
    /** Bulk-edit picker currently open: "category", "tag", or null. */
    var picker by mutableStateOf<String?>(null)
    val active get() = ids.isNotEmpty()
    fun isSelected(id: Long) = id in ids
    fun toggle(id: Long) { ids = if (id in ids) ids - id else ids + id }
    fun start(id: Long) { ids = ids + id }
    /** Selects all of [list]; if all are already selected, unselects them. */
    fun toggleAll(list: Collection<Long>) { ids = if (list.isNotEmpty() && ids.containsAll(list)) ids - list.toSet() else ids + list }
    fun selectAll(list: Collection<Long>) { ids = ids + list }
    fun clear() { ids = emptySet(); confirmDelete = false; picker = null }
    /** Drops ids that are no longer present (e.g. deleted elsewhere). */
    fun retain(existing: Set<Long>) { if (!existing.containsAll(ids)) ids = ids.intersect(existing) }
}

@Composable
fun rememberTxnSelection() = remember { TxnSelection() }

/** Click handler for a row: toggles in selection mode, otherwise opens. */
fun TxnSelection.click(id: Long, open: () -> Unit) { if (active) toggle(id) else open() }

/** Top bar shown in selection mode: close, "N selected", select all, bulk category/tag, delete. */
@Composable
fun SelectionTopBar(sel: TxnSelection, visibleIds: () -> Collection<Long>, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = sel::clear) { Icon(Icons.Filled.Close, stringResource(R.string.close_selection)) }
        Text(stringResource(R.string.selected_n, sel.ids.size.toString()), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.weight(1f))
        TextButton(onClick = { sel.selectAll(visibleIds()) }) { Text(stringResource(R.string.select_all)) }
        IconButton(onClick = { sel.picker = "category" }) { Icon(AppIcons.Category, stringResource(R.string.bulk_change_category)) }
        IconButton(onClick = { sel.picker = "tag" }) { Icon(AppIcons.Tag, stringResource(R.string.bulk_add_tag)) }
        IconButton(onClick = { sel.confirmDelete = true }) { Icon(Icons.Filled.Delete, stringResource(R.string.delete), tint = MaterialTheme.colorScheme.error) }
    }
}

/** Back exits selection mode; shows the delete confirmation and the bulk-edit pickers. */
@Composable
fun SelectionEffects(sel: TxnSelection, vm: AppViewModel) {
    BackHandler(enabled = sel.active && sel.picker == null) { sel.clear() }
    val deletedFmt = stringResource(R.string.deleted_n)
    val categoryDoneFmt = stringResource(R.string.bulk_category_done)
    val tagDoneFmt = stringResource(R.string.bulk_tag_done)
    val settings by vm.settings.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val tags by vm.tags.collectAsStateWithLifecycle()
    if (sel.confirmDelete && sel.active) {
        val n = sel.ids.size
        AlertDialog(
            onDismissRequest = { sel.confirmDelete = false },
            title = { Text(stringResource(R.string.confirm_delete_n, n.toString())) },
            confirmButton = {
                TextButton(onClick = {
                    val ids = sel.ids
                    sel.clear()
                    vm.deleteTxns(ids) { count -> String.format(Locale.US, deletedFmt, count.toString()) }
                }) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { sel.confirmDelete = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    if (sel.picker == "category" && sel.active) {
        PickerSheet(stringResource(R.string.bulk_change_category), onDismiss = { sel.picker = null }) {
            LazyColumn(Modifier.heightIn(max = 460.dp)) {
                for (type in listOf(TxnType.EXPENSE, TxnType.INCOME)) {
                    val list = categories.filter { it.type == type }
                    if (list.isEmpty()) continue
                    item(key = "head$type") {
                        Text(
                            stringResource(if (type == TxnType.EXPENSE) R.string.expense else R.string.income),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
                        )
                    }
                    val childrenOf = list.filter { it.parentId != null }.groupBy { it.parentId }
                    for (parent in list.filter { it.parentId == null }) {
                        item(key = parent.id) {
                            PickRow(parent.icon + "  " + parent.name(settings.arabic), indented = false) {
                                val ids = sel.ids; sel.clear()
                                vm.bulkSetCategory(ids, parent) { a, s -> String.format(Locale.US, categoryDoneFmt, a.toString(), s.toString()) }
                            }
                        }
                        items(childrenOf[parent.id].orEmpty(), key = { it.id }) { sub ->
                            PickRow(sub.icon + "  " + sub.name(settings.arabic), indented = true) {
                                val ids = sel.ids; sel.clear()
                                vm.bulkSetCategory(ids, sub) { a, s -> String.format(Locale.US, categoryDoneFmt, a.toString(), s.toString()) }
                            }
                        }
                    }
                }
            }
        }
    }
    if (sel.picker == "tag" && sel.active) {
        PickerSheet(stringResource(R.string.bulk_add_tag), onDismiss = { sel.picker = null }) {
            if (tags.isEmpty()) {
                Text(
                    stringResource(R.string.tags_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            } else {
                LazyColumn(Modifier.heightIn(max = 460.dp)) {
                    items(tags, key = { it.id }) { tag ->
                        PickRow(tag.name, indented = false) {
                            val ids = sel.ids; sel.clear()
                            vm.bulkAddTag(ids, tag) { a, s -> String.format(Locale.US, tagDoneFmt, a.toString(), s.toString()) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PickRow(label: String, indented: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick)
            .padding(start = if (indented) 36.dp else 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}
