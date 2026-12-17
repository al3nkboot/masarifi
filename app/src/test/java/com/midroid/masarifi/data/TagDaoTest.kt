package com.midroid.masarifi.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.midroid.masarifi.data.AppDatabase.Companion.configure
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** TagDao + TxnTagDao on the real Room schema (in-memory): links, clears, rename and the delete cascades. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class TagDaoTest {
    private lateinit var db: AppDatabase
    private val tags get() = db.tagDao()
    private val links get() = db.txnTagDao()

    @Before fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).configure().allowMainThreadQueries().build()
    }

    @After fun tearDown() = db.close()

    private suspend fun txn(note: String = ""): Long =
        db.txnDao().insert(Txn(type = TxnType.EXPENSE, amount = 1_000, accountId = 1, dateTime = 1, note = note))

    private suspend fun tag(name: String): Long = tags.insert(Tag(name = name))

    @Test fun linkAndUnlink() = runBlocking {
        val t = txn(); val a = tag("A"); val b = tag("B")
        links.link(TxnTag(t, a)); links.link(TxnTag(t, b))
        assertEquals(listOf(a, b), links.tagIdsForTxn(t))
        assertEquals(listOf(t), links.txnIdsForTag(a))
        assertEquals(2, links.forTxn(t).size)
        links.unlink(t, a)
        assertEquals(listOf(b), links.tagIdsForTxn(t))
        assertEquals(1, links.all().size)
    }

    @Test fun duplicateLinkIsIgnored() = runBlocking {
        val t = txn(); val a = tag("A")
        links.link(TxnTag(t, a)); links.link(TxnTag(t, a))
        assertEquals(1, links.all().size)
    }

    @Test fun clearForTxnOnlyClearsThatTransaction() = runBlocking {
        val t1 = txn(); val t2 = txn(); val a = tag("A"); val b = tag("B")
        links.link(TxnTag(t1, a)); links.link(TxnTag(t1, b)); links.link(TxnTag(t2, a))
        links.clearForTxn(t1)
        assertTrue(links.forTxn(t1).isEmpty())
        assertEquals(listOf(a), links.tagIdsForTxn(t2))
    }

    @Test fun clearForTagOnlyClearsThatTag() = runBlocking {
        val t = txn(); val a = tag("A"); val b = tag("B")
        links.link(TxnTag(t, a)); links.link(TxnTag(t, b))
        links.clearForTag(a)
        assertEquals(listOf(b), links.tagIdsForTxn(t))
    }

    @Test fun renameUpdatesTheRowAndNamesStayUnique() = runBlocking {
        val id = tag("Food")
        val t = tags.get(id)!!
        tags.update(t.copy(name = "Meals"))
        assertEquals("Meals", tags.get(id)!!.name)
        assertEquals(id, tags.byUuid(t.uuid)!!.id)
        tag("Travel")
        val err = runCatching { tags.update(tags.get(id)!!.copy(name = "Travel")) }.exceptionOrNull()
        assertNotNull("a duplicate tag name must be rejected", err)
        assertTrue("expected a UNIQUE error, got ${err?.message}", err?.message?.contains("UNIQUE") == true)
        assertEquals("Meals", tags.get(id)!!.name)
    }

    @Test fun deleteTagCascadesLinksButKeepsTransactions() = runBlocking {
        val t = txn(); val a = tag("A"); val b = tag("B")
        links.link(TxnTag(t, a)); links.link(TxnTag(t, b))
        tags.delete(tags.get(a)!!)
        assertNull(tags.get(a))
        assertEquals(listOf(b), links.tagIdsForTxn(t))
        assertNotNull(db.txnDao().get(t))
    }

    @Test fun deleteTxnCascadesLinksButKeepsTags() = runBlocking {
        val t = txn(); val a = tag("A")
        links.link(TxnTag(t, a))
        db.txnDao().delete(db.txnDao().get(t)!!)
        assertTrue(links.all().isEmpty())
        assertNotNull(tags.get(a))
    }

    @Test fun replaceForTxnSwapsLinksAndTouchesTheTransaction() = runBlocking {
        val t = txn(); val a = tag("A"); val b = tag("B"); val c = tag("C")
        links.link(TxnTag(t, a))
        links.replaceForTxn(t, listOf(b, c), at = 42)
        assertEquals(listOf(b, c), links.tagIdsForTxn(t))
        assertEquals(42L, db.txnDao().get(t)!!.updatedAt)
    }
}
