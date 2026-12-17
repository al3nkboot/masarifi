package com.midroid.masarifi.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.midroid.masarifi.R
import com.midroid.masarifi.ui.AppViewModel
import com.midroid.masarifi.ui.Route
import com.midroid.masarifi.ui.components.AppIcons

@Composable
fun AppRoot(vm: AppViewModel, openTxnId: Long?, onOpenTxnConsumed: () -> Unit, onLanguageChanged: () -> Unit) {
    val stack = remember { mutableStateListOf<Route>(Route.Home) }
    val snackbar = remember { SnackbarHostState() }
    val navigate: (Route) -> Unit = { stack.add(it) }
    val holder = rememberSaveableStateHolder()
    fun keyOf(i: Int) = "$i:${stack[i]}"
    val back: () -> Unit = {
        if (stack.size > 1) {
            holder.removeState(keyOf(stack.lastIndex))
            stack.removeAt(stack.lastIndex)
        }
    }

    LaunchedEffect(openTxnId) {
        if (openTxnId != null) { stack.add(Route.Edit(txnId = openTxnId)); onOpenTxnConsumed() }
    }
    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }
    val undoLabel = androidx.compose.ui.res.stringResource(R.string.undo)
    LaunchedEffect(undoLabel) {
        vm.undoEvents.collect { ev ->
            val r = snackbar.showSnackbar(ev.message, actionLabel = undoLabel, duration = androidx.compose.material3.SnackbarDuration.Long)
            if (r == androidx.compose.material3.SnackbarResult.ActionPerformed) vm.undoDelete(ev.rows)
        }
    }

    LaunchedEffect(undoLabel) {
        vm.billUndo.collect { ev ->
            val r = snackbar.showSnackbar(ev.message, actionLabel = undoLabel, duration = androidx.compose.material3.SnackbarDuration.Long)
            if (r == androidx.compose.material3.SnackbarResult.ActionPerformed) vm.undoBillPayment(ev.result)
        }
    }

    BackHandler(enabled = stack.size > 1) { back() }

    val r = stack.last()
    val key = keyOf(stack.lastIndex)
    holder.SaveableStateProvider(key) { RouteContent(r, vm, navigate, back, snackbar, onLanguageChanged) }
}

@Composable
private fun RouteContent(
    r: Route, vm: AppViewModel, navigate: (Route) -> Unit, back: () -> Unit,
    snackbar: SnackbarHostState, onLanguageChanged: () -> Unit,
) {
    when (r) {
        Route.Home -> HomeScaffold(vm, navigate, snackbar, onLanguageChanged)
        is Route.Edit -> AddEditScreen(vm, r, back, { navigate(Route.Categories) }, onOpenTxn = { id -> back(); navigate(Route.Edit(txnId = id)) })
        Route.Search -> SearchScreen(vm, null, navigate, back, snackbar)
        is Route.TxnList -> SearchScreen(vm, r, navigate, back, snackbar)
        Route.Duplicates -> DuplicatesScreen(vm, navigate, back, snackbar)
        Route.Categories -> CategoriesScreen(vm, back)
        Route.Tags -> TagsScreen(vm, back)
        Route.Templates -> TemplatesScreen(vm, back)
        Route.Recurring -> RecurringScreen(vm, back)
        Route.SmsSettings -> SmsSettingsScreen(vm, back, snackbar, onRepair = { navigate(Route.Repair) })
        Route.Repair -> RepairScreen(vm, back, snackbar)
        Route.Summary -> com.midroid.masarifi.ui.summary.SummaryScreen(vm, navigate, back, snackbar)
        Route.Backup -> BackupScreen(vm, back, snackbar, onLanguageChanged)
        Route.ImportExport -> ImportExportScreen(vm, back, snackbar)
        Route.Sync -> SyncScreen(vm, back, snackbar)
        is Route.BillEdit -> com.midroid.masarifi.ui.bills.BillEditScreen(vm, r.billId, back)
        Route.Warranties -> com.midroid.masarifi.ui.warranty.WarrantyListScreen(vm, navigate, back)
        is Route.WarrantyEdit -> com.midroid.masarifi.ui.warranty.WarrantyEditScreen(vm, r.id, back)
        is Route.WarrantyDetail -> com.midroid.masarifi.ui.warranty.WarrantyDetailScreen(vm, r.id, navigate, back)
        Route.Goals -> com.midroid.masarifi.ui.goals.GoalsScreen(vm, back)
        Route.Debts -> com.midroid.masarifi.ui.debts.DebtsScreen(vm, back)
        Route.ShoppingLists -> com.midroid.masarifi.ui.shopping.ShoppingListsScreen(vm, navigate, back)
        is Route.ShoppingList -> com.midroid.masarifi.ui.shopping.ShoppingListScreen(vm, r.id, back, snackbar)
        Route.Trips -> com.midroid.masarifi.ui.trips.TripsScreen(vm, back)
        Route.CardCycles -> com.midroid.masarifi.ui.plans.CardCyclesScreen(vm, back)
        Route.Installments -> com.midroid.masarifi.ui.plans.InstallmentsScreen(vm, back)
        Route.Jamaiya -> com.midroid.masarifi.ui.plans.JamaiyaScreen(vm, back)
        Route.Subscriptions -> SubscriptionsScreen(vm, back)
    }
}

@Composable
private fun HomeScaffold(vm: AppViewModel, navigate: (Route) -> Unit, snackbar: SnackbarHostState, onLanguageChanged: () -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val settings by vm.settings.collectAsStateWithLifecycle()
    val openBills by vm.openBills.collectAsStateWithLifecycle()
    LaunchedEffect(openBills) { if (openBills) { tab = 3; vm.openBills.value = false } }
    val openQuickAdd by vm.openQuickAdd.collectAsStateWithLifecycle()
    val fabExpanded = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(true) }
    // Floating bottom nav (3.2.0): hides while scrolling down, returns on scroll up / tab change.
    val density = androidx.compose.ui.platform.LocalDensity.current
    val navScroll = androidx.compose.runtime.remember {
        com.midroid.masarifi.ui.components.FloatingNavScroll(with(density) { 72.dp.toPx() })
    }
    LaunchedEffect(tab) { fabExpanded.value = true; navScroll.show() }
    val navConnection = androidx.compose.runtime.remember {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            override fun onPostScroll(
                consumed: androidx.compose.ui.geometry.Offset,
                available: androidx.compose.ui.geometry.Offset,
                source: androidx.compose.ui.input.nestedscroll.NestedScrollSource,
            ): androidx.compose.ui.geometry.Offset {
                // Only real scrolling of the content counts (consumed), not overscroll at the edges.
                if (consumed.y != 0f) navScroll.onScroll(consumed.y)
                return androidx.compose.ui.geometry.Offset.Zero
            }
        }
    }
    val navVisible = navScroll.visible
    val fabBottom by animateDpAsState(
        targetValue = if (navVisible) com.midroid.masarifi.ui.components.FloatingNavContentInset else 24.dp,
        animationSpec = tween(240, easing = FastOutSlowInEasing),
        label = "fabBottom",
    )
    androidx.compose.runtime.CompositionLocalProvider(com.midroid.masarifi.ui.components.LocalFabExpanded provides fabExpanded) {
    Box(Modifier.fillMaxSize()) {
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar, Modifier.padding(bottom = com.midroid.masarifi.ui.components.FloatingNavContentInset)) },
    ) { padding ->
        val missing by vm.cardSetupNeeded.collectAsStateWithLifecycle()
        val layoutDirection = androidx.compose.ui.platform.LocalLayoutDirection.current
        androidx.compose.foundation.layout.Column(
            // Content scrolls edge-to-edge behind the floating nav; only the top and horizontal
            // system insets apply, since the nav (and its own inset) floats over the content.
            Modifier.padding(
                start = padding.calculateStartPadding(layoutDirection),
                top = padding.calculateTopPadding(),
                end = padding.calculateEndPadding(layoutDirection),
            )
                .nestedScroll(navConnection)
        ) {
            if (com.midroid.masarifi.BuildConfig.SMS_ENABLED && missing.isNotEmpty()) CardSetupBanner(missing.joinToString("، ") { it.name }, onOpen = { navigate(Route.SmsSettings) }, onDismiss = { vm.dismissCardBanner() })
            val m = Modifier.weight(1f)
            when (tab) {
                0 -> TransScreen(vm, navigate, m)
                1 -> StatsScreen(vm, navigate, m)
                2 -> AccountsScreen(vm, navigate, m)
                3 -> com.midroid.masarifi.ui.bills.BillsScreen(vm, navigate, m)
                else -> MoreScreen(vm, navigate, m, onLanguageChanged)
            }
        }
    }
    // FAB and nav share one bottom Box: the FAB's bottom padding clears the nav while it is
    // visible and glides down to 24dp when the nav is hidden, so they never overlap.
    Box(
        Modifier
            .align(androidx.compose.ui.Alignment.BottomCenter)
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        // transactions: rows keep the name on the start side and the amount on the end side, so a centred FAB sits in the empty middle
        if ((tab == 0 && !vm.selectionActive) || tab == 3) {
            androidx.compose.material3.ExtendedFloatingActionButton(
                onClick = { if (tab == 3) navigate(Route.BillEdit()) else navigate(Route.Edit(date = vm.selectedDayForAdd())) },
                icon = { Icon(Icons.Filled.Add, stringResource(R.string.add)) },
                text = { Text(stringResource(R.string.add)) },
                expanded = fabExpanded.value,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(if (tab == 0) androidx.compose.ui.Alignment.BottomCenter else androidx.compose.ui.Alignment.BottomEnd)
                    .padding(end = if (tab == 0) 0.dp else 16.dp, bottom = fabBottom)
                    .testTag("home_fab"),
            )
        }
        com.midroid.masarifi.ui.components.FloatingBottomNav(
            visible = navVisible,
            selected = tab,
            items = listOf(
                R.string.tab_trans to AppIcons.Book,
                R.string.tab_stats to AppIcons.PieChart,
                R.string.tab_accounts to AppIcons.Wallet,
                R.string.tab_bills to AppIcons.Receipt,
                R.string.tab_more to AppIcons.MoreHoriz,
            ),
            onSelect = { tab = it },
            modifier = Modifier.align(androidx.compose.ui.Alignment.BottomCenter),
        )
    }
    }
    if (openQuickAdd) QuickAddSheet(vm) { vm.openQuickAdd.value = false }
    }
}

/** One-time banner after the 1.5.0 upgrade when some SMS account has no card digits (dismiss = never shown again). */
@Composable
private fun CardSetupBanner(names: String, onOpen: () -> Unit, onDismiss: () -> Unit) {
    com.midroid.masarifi.ui.components.InfoStrip(
        text = stringResource(R.string.card_banner_text, names), icon = AppIcons.Wallet,
        tint = MaterialTheme.colorScheme.onSecondaryContainer, container = MaterialTheme.colorScheme.secondaryContainer,
        onClick = onOpen, action = stringResource(R.string.card_banner_open), onDismiss = onDismiss,
    )
}
