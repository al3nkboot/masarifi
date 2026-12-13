package com.midroid.masarifi.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Issue #1: the extra SMS senders and the card mappings must still be there after a restart.
 * A restart means a fresh [SettingsStore] over the same preferences and a fresh database over the
 * same file, which is what these two tests build.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class SmsSettingsPersistenceTest {
    private val ctx = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun extraSendersSurviveARestart() {
        val first = SettingsStore(ctx)
        first.update { it.copy(extraSenders = "BankMuscat, Thawani\nOoredoo") }

        val restarted = SettingsStore(ctx)
        assertEquals("BankMuscat, Thawani\nOoredoo", restarted.current.extraSenders)
        assertEquals(listOf("BankMuscat", "Thawani", "Ooredoo"), restarted.current.extraSenderList)
    }

    @Test
    fun extraSendersSplitOnArabicComma() {
        // Issue #1: two ids typed with the Arabic comma «،» must become two ids, not one merged
        // string that never matches a sender (which made saving look broken).
        val store = SettingsStore(ctx)
        store.update { it.copy(extraSenders = "MyBank، 90012؛Thawani") }
        assertEquals(listOf("MyBank", "90012", "Thawani"), SettingsStore(ctx).current.extraSenderList)
    }

    @Test
    fun cardMappingSurvivesARestart() = runBlocking {
        val file = java.io.File(ctx.cacheDir, "persist-${System.nanoTime()}.db")
        val store = SettingsStore(ctx)
        store.update { it.copy(extraSenders = "Thawani") }

        val dbA = Room.databaseBuilder(ctx, AppDatabase::class.java, file.absolutePath).allowMainThreadQueries().build()
        val repoA = Repository(dbA, store)
        repoA.ensureDefaults()
        val account = repoA.accountDao.all().first()
        repoA.cardMappingDao.insert(CardMapping(bankId = "bankmuscat", last4 = "4321", accountId = account.id, label = "Visa"))
        dbA.close()

        val dbB = Room.databaseBuilder(ctx, AppDatabase::class.java, file.absolutePath).allowMainThreadQueries().build()
        val repoB = Repository(dbB, SettingsStore(ctx))
        val saved = repoB.cardMappingDao.all().singleOrNull { it.last4 == "4321" }
        assertNotNull(saved)
        assertEquals(account.id, saved!!.accountId)
        assertEquals("Visa", saved.label)
        assertEquals(listOf("Thawani"), SettingsStore(ctx).current.extraSenderList)
        dbB.close()
    }
}
