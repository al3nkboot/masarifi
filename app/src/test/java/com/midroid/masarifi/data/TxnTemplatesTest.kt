package com.midroid.masarifi.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Template JSON codec (round-trip + corrupt input) and template → transaction conversion. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class TxnTemplatesTest {

    private val coffee = TxnTemplate(
        id = "t1", name = "قهوة الصباح", type = TxnType.EXPENSE, amount = 1_500,
        accountId = 3, categoryId = 7, note = "من المقهى",
    )
    private val salary = TxnTemplate(
        id = "t2", name = "Salary", type = TxnType.INCOME, amount = 900_000,
        accountId = 3, categoryId = null, note = "",
    )

    @Test
    fun encodeDecode_roundTripsAllFields() {
        val decoded = TxnTemplates.decode(TxnTemplates.encode(listOf(coffee, salary)))
        assertEquals(listOf(coffee, salary), decoded)
        assertEquals(emptyList<TxnTemplate>(), TxnTemplates.decode(TxnTemplates.encode(emptyList())))
    }

    @Test
    fun decode_blankOrGarbage_isEmpty() {
        assertEquals(emptyList<TxnTemplate>(), TxnTemplates.decode(""))
        assertEquals(emptyList<TxnTemplate>(), TxnTemplates.decode("   "))
        assertEquals(emptyList<TxnTemplate>(), TxnTemplates.decode("not json"))
        assertEquals(emptyList<TxnTemplate>(), TxnTemplates.decode("""{"name":"x"}"""))
        assertEquals(emptyList<TxnTemplate>(), TxnTemplates.decode("[1,2,3]"))
    }

    @Test
    fun decode_skipsInvalidEntriesKeepsValidOnes() {
        val json = """
            [
              {"id":"ok","name":"بنزين","type":1,"amount":20000,"accountId":3,"categoryId":7,"note":""},
              {"id":"bad-type","name":"تحويل","type":2,"amount":5000,"accountId":3},
              {"id":"zero-amount","name":"صفر","type":1,"amount":0,"accountId":3},
              {"id":"no-account","name":"بلا حساب","type":1,"amount":5000},
              {"id":"blank-name","name":"  ","type":0,"amount":5000,"accountId":3},
              "junk",
              {"name":"بلا معرّف","type":0,"amount":5000,"accountId":3,"categoryId":0}
            ]
        """.trimIndent()
        val decoded = TxnTemplates.decode(json)
        assertEquals(2, decoded.size)
        assertEquals("ok", decoded[0].id)
        assertEquals(20_000L, decoded[0].amount)
        // Missing id gets a fresh one; a non-positive categoryId means "no category".
        assertTrue(decoded[1].id.isNotBlank())
        assertEquals(null, decoded[1].categoryId)
    }

    private val accounts = listOf(Account(id = 3, name = "نقد"))
    private val categories = listOf(
        Category(id = 7, type = TxnType.EXPENSE, nameAr = "مقاهي", nameEn = "Cafes", emoji = "☕"),
        Category(id = 8, type = TxnType.INCOME, nameAr = "راتب", nameEn = "Salary", emoji = "💼"),
    )

    @Test
    fun apply_buildsTxnDatedNowWithTemplateValues() {
        val now = 1_760_000_000_000L
        val r = TxnTemplates.apply(coffee, now, accounts, categories)
        assertTrue(r is TemplateApply.Ok)
        val txn = (r as TemplateApply.Ok).txn
        assertEquals(TxnType.EXPENSE, txn.type)
        assertEquals(1_500L, txn.amount)
        assertEquals(3L, txn.accountId)
        assertEquals(7L, txn.categoryId)
        assertEquals("من المقهى", txn.note)
        assertEquals(now, txn.dateTime)
        assertEquals(0L, txn.id)
    }

    @Test
    fun apply_missingAccountOrCategory_createsNothing() {
        val now = 1_760_000_000_000L
        assertEquals(
            TemplateApply.AccountMissing,
            TxnTemplates.apply(coffee.copy(accountId = 99), now, accounts, categories),
        )
        assertEquals(
            TemplateApply.CategoryMissing,
            TxnTemplates.apply(coffee.copy(categoryId = 99), now, accounts, categories),
        )
        // Category exists but belongs to the other type: also treated as missing.
        assertEquals(
            TemplateApply.CategoryMissing,
            TxnTemplates.apply(coffee.copy(categoryId = 8), now, accounts, categories),
        )
        // No category on the template: applies fine.
        assertTrue(TxnTemplates.apply(salary, now, accounts, categories) is TemplateApply.Ok)
    }
}
