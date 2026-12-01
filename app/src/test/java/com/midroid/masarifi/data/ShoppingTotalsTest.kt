package com.midroid.masarifi.data

import org.junit.Assert.assertEquals
import org.junit.Test

class ShoppingTotalsTest {
    private fun item(price: Long?, checked: Boolean = false) = ShoppingItem(listId = 1, name = "x", price = price, checked = checked)

    @Test fun uncheckedItemsUseEveryPricedItem() {
        assertEquals(4500L, ShoppingTotals.expense(listOf(item(1500), item(3000), item(null))))
    }

    @Test fun checkedItemsUseOnlyCheckedPricedItems() {
        assertEquals(3000L, ShoppingTotals.expense(listOf(item(1500), item(3000, checked = true), item(null, checked = true))))
    }

    @Test fun checkedItemWithoutPriceDoesNotFallBackToAll() {
        assertEquals(0L, ShoppingTotals.expense(listOf(item(1500), item(null, checked = true))))
    }

    @Test fun noPricesIsZero() {
        assertEquals(0L, ShoppingTotals.expense(listOf(item(null), item(null, checked = true))))
    }

    @Test fun emptyListIsZero() {
        assertEquals(0L, ShoppingTotals.expense(emptyList()))
    }
}
