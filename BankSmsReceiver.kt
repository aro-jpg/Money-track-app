package com.example.mymoneytracker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony

class BankSmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        val body = messages.joinToString(" ") { it.messageBody.orEmpty() }
        val parsed = SmsParser.parse(body) ?: return
        // Store as a pending-to-review entry; the app labels it as SMS detected.
        TransactionStore(context).add(
            MoneyTransaction(System.currentTimeMillis(), parsed.amount, parsed.type,
                "Bank SMS", parsed.description, System.currentTimeMillis(), "SMS (review)")
        )
    }
}
