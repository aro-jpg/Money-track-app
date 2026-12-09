package com.example.mymoneytracker

data class ParsedBankMessage(val amount: Double, val type: String, val description: String)

object SmsParser {
    // Conservative starter parser: only accepts messages with a clear debit/credit keyword and amount.
    // Review every detected item before saving it.
    private val amountRegex = Regex("(?i)(?:INR|Rs\\.?|₹)\\s*([0-9,]+(?:\\.[0-9]{1,2})?)|(?:debited|credited|spent|received)[^0-9]{0,30}([0-9,]+(?:\\.[0-9]{1,2})?)")
    fun parse(body: String): ParsedBankMessage? {
        val lower = body.lowercase()
        if (listOf("otp", "one time password", "verification code", "login code").any { it in lower }) return null
        val type = when {
            listOf("credited", "received", "deposit", "deposited").any { it in lower } -> "Credit"
            listOf("debited", "spent", "purchase", "withdrawn", "withdrawal").any { it in lower } -> "Debit"
            else -> return null
        }
        val match = amountRegex.find(body) ?: return null
        val raw = match.groupValues.drop(1).firstOrNull { it.isNotBlank() } ?: return null
        val amount = raw.replace(",", "").toDoubleOrNull() ?: return null
        if (amount <= 0 || amount > 100000000) return null
        return ParsedBankMessage(amount, type, "Detected from bank SMS — please verify")
    }
}
