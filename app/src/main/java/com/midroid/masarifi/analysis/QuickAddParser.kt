package com.midroid.masarifi.analysis

import com.midroid.masarifi.data.Category
import com.midroid.masarifi.data.TxnType
import com.midroid.masarifi.sms.MerchantCategorizer
import com.midroid.masarifi.sms.SmsParser
import com.midroid.masarifi.util.Money

/** One-sentence quick add ("صرفت 250 قهوة" / "spent 20 coffee"), rule-based and fully on-device. */
object QuickAddParser {
    data class Result(
        val amount: Long,
        val type: Int,
        val categoryId: Long?,
        val note: String,
        val raw: String,
    )

    private val incomeWords = listOf("استلمت", "دخل", "راتب", "received", "income", "got", "salary", "earned")
    private val expenseWords = listOf("صرفت", "اشتريت", "دفعت", "مصروف", "spent", "paid", "bought", "expense")
    private val typeWords = incomeWords + expenseWords
    private val categorizer = MerchantCategorizer()
    private const val PUNCT = "،,;؛:!?()[]{}«»\"'-."

    fun parse(raw: String, categories: List<Category>): Result? {
        val text = SmsParser.normalize(raw)
        if (text.isBlank()) return null
        val tokens = text.split(Regex("\\s+")).filter { it.isNotBlank() }
        val amountIndex = tokens.indexOfFirst { amountOf(it) != null }
        if (amountIndex < 0) return null
        val amount = amountOf(tokens[amountIndex]) ?: return null
        val leftover = tokens.filterIndexed { i, _ -> i != amountIndex }
        val search = leftover.joinToString(" ").lowercase()
        val type = if (incomeWords.any { SmsParser.containsWord(search, it) }) TxnType.INCOME else TxnType.EXPENSE
        val categoryId = findCategory(categories.filter { it.type == type }, search)
        val note = leftover
            .filterNot { token -> typeWords.any { SmsParser.containsWord(token.lowercase(), it) } }
            .joinToString(" ")
            .trim(*PUNCT.toCharArray())
            .replace(Regex("\\s+"), " ")
        return Result(amount, type, categoryId, note, raw)
    }

    private fun amountOf(token: String): Long? = Money.parse(token.trim(*PUNCT.toCharArray()))

    private fun findCategory(categories: List<Category>, text: String): Long? {
        categories.firstOrNull { c -> matches(c.nameAr, text) || matches(c.nameEn, text) }?.let { return it.id }
        categories.firstOrNull { c -> c.key?.let { SmsParser.containsWord(text, it.lowercase()) } == true }?.let { return it.id }
        return categories.firstOrNull { it.key == categorizer.categorize(text) }?.id
    }

    private fun matches(name: String, text: String): Boolean {
        val n = name.trim().replace(Regex("\\s+"), " ").lowercase()
        return n.isNotEmpty() && SmsParser.containsWord(text, n)
    }
}
