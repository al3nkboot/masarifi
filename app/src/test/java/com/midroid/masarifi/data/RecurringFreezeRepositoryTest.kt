package com.midroid.masarifi.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.midroid.masarifi.data.AppDatabase.Companion.configure
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Freeze / resume from the UI persists the flag without touching the rule's schedule. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class RecurringFreezeRepositoryTest {
    private lateinit var db: AppDatabase
    private lateinit var repo: Repository
    private val nextDate = 1_700_000_000_000L

    @Before fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).configure().allowMainThreadQueries().build()
        repo = Repository(db, SettingsStore(ctx, "freeze_test"))
    }
    @After fun tearDown() = db.close()

    @Test fun freezePersistsKeepsSchedule_thenResumeClears() = runBlocking {
        val id = repo.recurringDao.insert(
            Recurring(type = TxnType.EXPENSE, amount = 1_000, accountId = 1, frequency = Repeat.MONTHLY, nextDate = nextDate),
        )
        repo.setRecurringFrozen(id, true)
        val frozen = repo.recurringDao.get(id)!!
        assertTrue(frozen.frozen)
        assertTrue(frozen.active)
        assertEquals(nextDate, frozen.nextDate)

        repo.setRecurringFrozen(id, false)
        val resumed = repo.recurringDao.get(id)!!
        assertFalse(resumed.frozen)
        assertEquals(nextDate, resumed.nextDate)
    }
}
