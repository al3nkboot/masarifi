package com.midroid.masarifi.ui

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.midroid.masarifi.data.Tag
import com.midroid.masarifi.data.Txn
import com.midroid.masarifi.data.TxnTag
import com.midroid.masarifi.data.TxnType
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.util.UUID

/**
 * The tag actions of AppViewModel run on viewModelScope: the returned Job is joined, then the DAO is read
 * back. AppViewModel is an AndroidViewModel over MasarifiApp, which Robolectric provides, so it can be
 * constructed directly. Names carry a per-test suffix because the app database is a process-wide singleton.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class TagsViewModelTest {
    private lateinit var vm: AppViewModel
    private val suffix = UUID.randomUUID().toString().take(8)

    @Before fun setUp() {
        vm = AppViewModel(ApplicationProvider.getApplicationContext<Application>())
    }

    private val tags get() = vm.repo.database.tagDao()
    private val links get() = vm.repo.database.txnTagDao()

    @Test fun renameTagTrimsAndPersists() = runBlocking {
        val id = tags.insert(Tag(name = "Food-$suffix"))
        vm.renameTag(tags.get(id)!!, "  Meals-$suffix  ").join()
        assertEquals("Meals-$suffix", tags.get(id)!!.name)
    }

    @Test fun renameTagIgnoresBlankSameAndDuplicateNames() = runBlocking {
        val food = tags.insert(Tag(name = "Food-$suffix"))
        tags.insert(Tag(name = "Travel-$suffix"))
        vm.renameTag(tags.get(food)!!, "   ").join()
        assertEquals("Food-$suffix", tags.get(food)!!.name)
        vm.renameTag(tags.get(food)!!, "Food-$suffix").join()
        assertEquals("Food-$suffix", tags.get(food)!!.name)
        vm.renameTag(tags.get(food)!!, "travel-$suffix").join() // case-insensitive duplicate
        assertEquals("Food-$suffix", tags.get(food)!!.name)
    }

    @Test fun deleteTagRemovesItAndItsLinksButKeepsTransactions() = runBlocking {
        val txn = vm.repo.txnDao.insert(Txn(type = TxnType.EXPENSE, amount = 100, accountId = 1, dateTime = 1))
        val tag = tags.insert(Tag(name = "Work-$suffix"))
        links.link(TxnTag(txn, tag))
        vm.deleteTag(tags.get(tag)!!).join()
        assertNull(tags.get(tag))
        assertTrue(links.forTxn(txn).isEmpty())
        assertNotNull(vm.repo.txnDao.get(txn))
    }
}
