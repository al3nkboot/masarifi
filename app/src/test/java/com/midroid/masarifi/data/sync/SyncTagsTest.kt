package com.midroid.masarifi.data.sync

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.midroid.masarifi.data.AppDatabase
import com.midroid.masarifi.data.AppDatabase.Companion.configure
import com.midroid.masarifi.data.Defaults
import com.midroid.masarifi.data.Repository
import com.midroid.masarifi.data.SettingsStore
import com.midroid.masarifi.data.Tag
import com.midroid.masarifi.data.Txn
import com.midroid.masarifi.data.TxnTag
import com.midroid.masarifi.data.TxnType
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Two devices syncing tags and transaction↔tag links through one in-memory sync file. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class SyncTagsTest {
    class MemFile(var text: String? = null) : SyncFile {
        override fun read() = text
        override fun write(text: String) { this.text = text }
    }

    inner class Dev(val name: String) {
        private val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db: AppDatabase = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).configure().allowMainThreadQueries().build()
        val settings = SettingsStore(ctx, "settings_$name")
        val repo = Repository(db, settings)
        val store = SyncStore(ctx, name, "sync_$name")
        val svc = SyncService(repo, settings, store) { "3.3.0" }
        fun sync(f: SyncFile) = runBlocking { svc.sync(f, "manual", false) }
        fun records() = runBlocking { svc.exportLocal().records }
        fun cash() = runBlocking { repo.accountDao.all().first { it.uuid == Defaults.CASH_ACCOUNT_UUID }.id }
    }

    private val devs = ArrayList<Dev>()
    private fun dev(n: String) = Dev(n).also { devs += it }
    @After fun close() = devs.forEach { it.db.close() }

    @Test fun tagsAndLinksTravelBetweenDevices() = runBlocking {
        val a = dev("a"); val b = dev("b"); val f = MemFile()
        a.repo.ensureDefaults(); b.repo.ensureDefaults()

        val txnId = a.repo.txnDao.insert(Txn(type = TxnType.EXPENSE, amount = 1_000, accountId = a.cash(), dateTime = 1_000, updatedAt = 1_000))
        val txnUuid = a.repo.txnDao.get(txnId)!!.uuid
        val workId = a.db.tagDao().insert(Tag(name = "Work", color = "#ff5500", uuid = "tag-work", updatedAt = 1_000))
        val homeId = a.db.tagDao().insert(Tag(name = "Home", uuid = "tag-home", updatedAt = 1_000))
        a.db.txnTagDao().link(TxnTag(txnId, workId))
        a.db.txnTagDao().link(TxnTag(txnId, homeId))

        a.sync(f); b.sync(f)
        val bTags = b.db.tagDao().all()
        assertEquals(listOf("Home", "Work"), bTags.map { it.name })
        assertEquals("#ff5500", bTags.first { it.name == "Work" }.color)
        val bTxn = b.repo.txnDao.all().single()
        assertEquals(txnUuid, bTxn.uuid)
        assertEquals(setOf("tag-work", "tag-home"), b.db.txnTagDao().tagIdsForTxn(bTxn.id).map { id -> bTags.first { it.id == id }.uuid }.toSet())

        // B edits the tag and replaces the links, then syncs back to A
        val bWork = bTags.first { it.name == "Work" }
        b.db.tagDao().update(bWork.copy(color = "#00ff00", updatedAt = 2_000))
        b.db.txnTagDao().replaceForTxn(bTxn.id, listOf(bWork.id), at = 2_000)
        b.sync(f); a.sync(f)
        val aWork = a.db.tagDao().byUuid("tag-work")!!
        assertEquals("#00ff00", aWork.color)
        val aTxn = a.repo.txnDao.all().single()
        assertEquals(listOf(aWork.id), a.db.txnTagDao().tagIdsForTxn(aTxn.id))

        // B deletes Home; A drops it and keeps the remaining link
        b.db.tagDao().delete(b.db.tagDao().byUuid("tag-home")!!)
        b.sync(f); a.sync(f)
        assertEquals(listOf("Work"), a.db.tagDao().all().map { it.name })
        assertEquals(listOf(aWork.id), a.db.txnTagDao().tagIdsForTxn(aTxn.id))
    }

    @Test fun sameNameTagsMergeAndKeepLinks() = runBlocking {
        val a = dev("a"); val b = dev("b"); val f = MemFile()
        a.repo.ensureDefaults(); b.repo.ensureDefaults()

        val ta = a.repo.txnDao.insert(Txn(type = TxnType.EXPENSE, amount = 1_000, accountId = a.cash(), dateTime = 1_000, updatedAt = 1_000))
        val tb = b.repo.txnDao.insert(Txn(type = TxnType.EXPENSE, amount = 2_000, accountId = b.cash(), dateTime = 1_000, updatedAt = 1_000))
        val tagA = a.db.tagDao().insert(Tag(name = "Work", uuid = "tag-a", updatedAt = 1_000))
        val tagB = b.db.tagDao().insert(Tag(name = "Work", uuid = "tag-b", updatedAt = 1_000))
        a.db.txnTagDao().link(TxnTag(ta, tagA))
        b.db.txnTagDao().link(TxnTag(tb, tagB))

        a.sync(f); b.sync(f); a.sync(f); b.sync(f)
        for (d in listOf(a, b)) {
            val tag = d.db.tagDao().all().single()
            assertEquals("Work", tag.name)
            assertEquals("tag-a", tag.uuid)
            val txns = d.repo.txnDao.all()
            assertEquals(2, txns.size)
            for (t in txns) assertEquals(listOf(tag.id), d.db.txnTagDao().tagIdsForTxn(t.id))
        }
        assertEquals(a.records(), b.records())
    }
}
