package com.midroid.masarifi.ui.screens

import com.midroid.masarifi.ui.theme.Spacing

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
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
import com.midroid.masarifi.analysis.TagStats
import com.midroid.masarifi.data.Tag
import com.midroid.masarifi.ui.AppViewModel
import com.midroid.masarifi.ui.Fmt
import com.midroid.masarifi.ui.components.AppIcons
import com.midroid.masarifi.ui.components.ConfirmDialog
import com.midroid.masarifi.ui.components.EmptyState
import com.midroid.masarifi.ui.theme.AppTheme

/**
 * «الوسوم»: rename or delete user tags. Deleting a tag never deletes transactions: the links go through the
 * txn_tags foreign-key cascade. Opened from the More/settings tab.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagsScreen(vm: AppViewModel, onBack: () -> Unit) {
    val tags by vm.tags.collectAsStateWithLifecycle()
    val links by vm.txnTags.collectAsStateWithLifecycle()
    val txns by vm.txns.collectAsStateWithLifecycle()
    val s by vm.settings.collectAsStateWithLifecycle()
    var renaming by remember { mutableStateOf<Tag?>(null) }
    var deleting by remember { mutableStateOf<Tag?>(null) }
    // Sorted by expense total descending, then name.
    val stats = remember(tags, links, txns) { TagStats.compute(tags, links, txns) }
    val counts = remember(stats) { stats.associate { it.tag.id to it.count } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.tags)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (tags.isEmpty()) EmptyState(stringResource(R.string.tags_empty))
            else LazyColumn(Modifier.fillMaxSize()) {
                items(stats, key = { it.tag.id }) { stat ->
                    val tag = stat.tag
                    val count = stat.count
                    Row(
                        Modifier.fillMaxWidth().padding(start = Spacing.lg, end = Spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(AppIcons.Tag, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(Spacing.md))
                        Column(Modifier.weight(1f)) {
                            Text(tag.name, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                stringResource(R.string.tag_usage, count),
                                style = MaterialTheme.typography.bodySmall,
                                color = AppTheme.colors.muted,
                            )
                            val totals = buildList {
                                if (stat.expenseTotal > 0) add(stringResource(R.string.tag_stats_expense, Fmt.money(stat.expenseTotal, s)))
                                if (stat.incomeTotal > 0) add(stringResource(R.string.tag_stats_income, Fmt.money(stat.incomeTotal, s)))
                            }
                            if (totals.isNotEmpty()) {
                                Text(
                                    totals.joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AppTheme.colors.muted,
                                )
                            }
                        }
                        IconButton(onClick = { renaming = tag }) {
                            Icon(Icons.Outlined.Edit, stringResource(R.string.tag_rename_cd, tag.name), tint = AppTheme.colors.muted, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { deleting = tag }) {
                            Icon(Icons.Filled.Delete, stringResource(R.string.tag_delete_cd, tag.name), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                        }
                    }
                    HorizontalDivider(color = AppTheme.colors.divider)
                }
            }
        }
    }

    renaming?.let { tag ->
        RenameTagDialog(
            tag = tag,
            existing = tags,
            onDismiss = { renaming = null },
            onSave = { name -> vm.renameTag(tag, name) },
        )
    }
    deleting?.let { tag ->
        ConfirmDialog(
            stringResource(R.string.tag_delete_title),
            stringResource(R.string.tag_delete_text, tag.name, counts[tag.id] ?: 0),
            stringResource(R.string.delete),
            { vm.deleteTag(tag) },
            { deleting = null },
        )
    }
}

/** Chips that filter a transaction list by one tag; shared by the search screen and the transactions list. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagFilterRow(tags: List<Tag>, selected: Long?, modifier: Modifier = Modifier, onSelect: (Long?) -> Unit) {
    if (tags.isEmpty()) return
    Row(
        modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        FilterChip(selected = selected == null, onClick = { onSelect(null) }, label = { Text(stringResource(R.string.filter_all)) })
        tags.forEach { tag ->
            FilterChip(selected = selected == tag.id, onClick = { onSelect(tag.id) }, label = { Text(tag.name) })
        }
    }
}

@Composable
private fun RenameTagDialog(tag: Tag, existing: List<Tag>, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by remember { mutableStateOf(tag.name) }
    val trimmed = name.trim()
    val duplicate = existing.any { it.id != tag.id && it.name.equals(trimmed, ignoreCase = true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.tag_rename)) },
        text = {
            Column {
                OutlinedTextField(
                    name, { name = it },
                    label = { Text(stringResource(R.string.tag_name)) },
                    singleLine = true,
                    isError = duplicate,
                )
                if (duplicate) {
                    Spacer(Modifier.height(Spacing.xs))
                    Text(
                        stringResource(R.string.tag_name_exists),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(trimmed); onDismiss() },
                enabled = trimmed.isNotEmpty() && !duplicate,
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
