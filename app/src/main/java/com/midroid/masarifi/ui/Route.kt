package com.midroid.masarifi.ui

import com.midroid.masarifi.data.TxnType

sealed interface Route {
    data object Home : Route
    data class Edit(val txnId: Long? = null, val date: Long? = null, val type: Int = TxnType.EXPENSE) : Route
    data object Search : Route
    data class TxnList(val title: String, val categoryId: Long? = null, val accountId: Long? = null, val from: Long? = null, val to: Long? = null, val note: String? = null, val type: Int? = null) : Route
    data object Categories : Route
    data object Tags : Route
    data object Templates : Route
    data object Recurring : Route
    data object SmsSettings : Route
    data object Backup : Route
    data object ImportExport : Route
    data object Duplicates : Route
    data object Sync : Route
    data object Repair : Route
    data object Summary : Route
    data class BillEdit(val billId: Long? = null) : Route
    data object Warranties : Route
    data class WarrantyEdit(val id: Long? = null) : Route
    data class WarrantyDetail(val id: Long) : Route
    data object Goals : Route
    data object Debts : Route
    data object ShoppingLists : Route
    data class ShoppingList(val id: Long) : Route
    data object Trips : Route
    data object CardCycles : Route
    data object Installments : Route
    data object Jamaiya : Route
    data object Subscriptions : Route
}
