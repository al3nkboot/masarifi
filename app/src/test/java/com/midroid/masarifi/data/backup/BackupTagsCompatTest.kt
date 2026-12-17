package com.midroid.masarifi.data.backup

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.midroid.masarifi.data.AppDatabase
import com.midroid.masarifi.data.AppDatabase.Companion.configure
import com.midroid.masarifi.data.Repository
import com.midroid.masarifi.data.SettingsStore
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * The smallest backup fixture (compat/backup-1.7.2.json, schema 4) restores without tags as before, and a
 * clone of it carrying the optional "tags"/"txnTags" arrays restores them - dropping links whose
 * transaction or tag is not in the file.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class BackupTagsCompatTest {
    private val json = javaClass.classLoader!!.getResource("compat/backup-1.7.2.json")!!.readText()

    /** The fixture plus what a 3.3.0 file adds; two links point at rows that do not exist and must be dropped on restore. */
    private fun clonedWithTags(): String {
        val o = JSONObject(json)
        o.put("tags", JSONArray().apply {
            put(JSONObject().put("id", 1).put("name", "Work").put("color", "#ff5500").put("uuid", "tag-work").put("updatedAt", 111))
            put(JSONObject().put("id", 2).put("name", "Home").put("uuid", "tag-home").put("updatedAt", 112))
        })
        o.put("txnTags", JSONArray().apply {
            put(JSONObject().put("txnId", 1).put("tagId", 1))
            put(JSONObject().put("txnId", 1).put("tagId", 2))
            put(JSONObject().put("txnId", 2).put("tagId", 1))
            put(JSONObject().put("txnId", 99).put("tagId", 1))
            put(JSONObject().put("txnId", 1).put("tagId", 99))
        })
        return o.toString()
    }

    private class Fresh(val db: AppDatabase, val repo: Repository, val settings: SettingsStore)

    private fun fresh(prefs: String): Fresh {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).configure().allowMainThreadQueries().build()
        val settings = SettingsStore(ctx, prefs)
        return Fresh(db, Repository(db, settings), settings)
    }

    @Test fun oldBackupWithoutTagsRestoresWithNoTags() = runBlocking {
        val f = fresh("backup_tags_old")
        try {
            f.repo.ensureDefaults()
            val d = BackupCodec.decode(json)
            assertTrue(d.tags.isEmpty())
            assertTrue(d.txnTags.isEmpty())
            BackupService(f.repo, f.settings) { "3.3.0" }.restore(d)
            assertEquals(4, f.repo.txnDao.all().size)
            assertTrue(f.repo.database.tagDao().all().isEmpty())
            assertTrue(f.repo.database.txnTagDao().all().isEmpty())
            // an old file is re-encoded without the optional arrays
            val encoded = JSONObject(BackupCodec.encode(BackupService(f.repo, f.settings) { "3.3.0" }.snapshot()))
            assertFalse(encoded.has("tags"))
            assertFalse(encoded.has("txnTags"))
        } finally {
            f.db.close()
        }
    }

    @Test fun clonedFixtureWithTagsRestoresTagsAndOnlyExistingLinks() = runBlocking {
        val f = fresh("backup_tags_new")
        try {
            f.repo.ensureDefaults()
            val d = BackupCodec.decode(clonedWithTags())
            assertEquals(listOf("Work", "Home"), d.tags.map { it.name })
            assertEquals("#ff5500", d.tags.first().color)
            assertEquals(5, d.txnTags.size) // the codec keeps the file as written; restore is what validates
            BackupService(f.repo, f.settings) { "3.3.0" }.restore(d)

            val tags = f.repo.database.tagDao().all()
            assertEquals(listOf("Home", "Work"), tags.map { it.name }) // ordered by name
            assertEquals(setOf("tag-home", "tag-work"), tags.map { it.uuid }.toSet())
            assertEquals(4, f.repo.txnDao.all().size)
            val links = f.repo.database.txnTagDao()
            assertEquals(3, links.all().size) // txn 99 and tag 99 were dropped
            assertEquals(listOf(1L, 2L), links.tagIdsForTxn(1))
            assertEquals(listOf(1L), links.tagIdsForTxn(2))

            // and the tags survive a snapshot → encode → decode round trip
            val snapshot = BackupService(f.repo, f.settings) { "3.3.0" }.snapshot()
            val encoded = JSONObject(BackupCodec.encode(snapshot))
            assertTrue(encoded.has("tags"))
            assertTrue(encoded.has("txnTags"))
            val back = BackupCodec.decode(encoded.toString())
            assertEquals(snapshot.tags, back.tags)
            assertEquals(snapshot.txnTags, back.txnTags)
        } finally {
            f.db.close()
        }
    }
}
