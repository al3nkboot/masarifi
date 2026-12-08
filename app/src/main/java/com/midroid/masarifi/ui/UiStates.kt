package com.midroid.masarifi.ui

// 3.1.0: the dialog/state declarations that used to sit at the top of AppViewModel.kt.
// Same package, so no call site changed.

import android.net.Uri
import com.midroid.masarifi.data.Account
import com.midroid.masarifi.data.Txn
import com.midroid.masarifi.data.backup.BackupData
import com.midroid.masarifi.data.mm.MmImportResult
import com.midroid.masarifi.data.mm.MmPlan

/** Money Manager import dialog state. */
sealed interface MmUi {
    data object Reading : MmUi
    data class Preview(val plan: MmPlan) : MmUi
    data object Importing : MmUi
    data class Done(val result: MmImportResult) : MmUi
    /** code: legacy_xls | no_header | generic */
    data class Error(val code: String) : MmUi
}

/** Device-sync dialog state. */
sealed interface SyncUi {
    data object Busy : SyncUi
    data class ConfirmOpen(val uri: Uri, val label: String, val items: Int, val devices: List<String>) : SyncUi
    data class Mismatch(val newId: String, val oldId: String) : SyncUi
    data class Error(val code: String) : SyncUi
}

/** Restore-from-backup dialog state. */
sealed interface RestoreUi {
    data object Reading : RestoreUi
    data class Preview(val data: BackupData) : RestoreUi
    data object Restoring : RestoreUi
    /** code: newer | invalid | generic */
    data class Error(val code: String) : RestoreUi
    /** App CSV export picked under «استعادة»: merged into the current data (duplicates skipped). */
    data class CsvConfirm(val uri: Uri, val rows: Int) : RestoreUi
}

/** Snackbar with an "undo" action after a bulk delete. */
data class UndoEvent(val message: String, val rows: List<Txn>)

/** Per-account computed balance. */
data class AccountBalance(val account: Account, val balance: Long)
