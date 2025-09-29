package com.example.contactmessengerapp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log

class SMSReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (Telephony.Sms.Intents.SMS_RECEIVED_ACTION != intent.action) return

        val dbHelper = ContactDatabaseHelper(context)
        val pdus = Telephony.Sms.Intents.getMessagesFromIntent(intent)

        Thread {
            for (sms in pdus) {
                val sender = sms.displayOriginatingAddress ?: continue
                val content = sms.displayMessageBody ?: ""
                val now = System.currentTimeMillis()

                Log.d("MSG_TRACE", "📩 RECEIVED: from=[$sender] content=\"$content\"")

                // ✅ Drop if message is from our own number (use SIM number if available, else fallback)
                val myNumber = MyApp.getDevicePhoneNumber(context)
                if (MyApp.normalizePhone(sender) == myNumber) {
                    Log.d("MSG_TRACE", "❌ Dropped self-sent echo (device number): \"$content\" from [$sender]")
                    continue
                }

                // ✅ Drop if it's a recent echo (same content, same contact, short delay)
                if (OutgoingEchoGuard.isEchoAndConsume(sender, content, now)) {
                    Log.d("MSG_TRACE", "❌ Dropped echo from [$sender]: \"$content\" (matched pending)")
                    continue
                }

                val contact = findContactByPhoneRobust(dbHelper, sender)
                    ?: run {
                        val newContact = Contact(
                            name = sender,
                            phone = sender,
                            email = "",
                            address = "",
                            notes = ""
                        )
                        val id = dbHelper.insertContact(newContact).toInt()
                        Log.d("MSG_TRACE", "🆕 Created contact: [$sender] → id=$id")
                        newContact.copy(id = id)
                    }

                dbHelper.insertMessage(contact.id, content, isSent = false, timestamp = now)
                Log.d("MSG_TRACE", "📝 INSERTED: RECEIVED \"$content\" for ${contact.id} at $now")

                // 👇 Notify UIs
                context.sendBroadcast(
                    Intent(ConversationActivity.ACTION_NEW_MESSAGE)
                        .putExtra("contactId", contact.id)
                        .setPackage(context.packageName)
                )
                context.sendBroadcast(
                    Intent(ConversationActivity.ACTION_MESSAGES_UPDATED)
                        .setPackage(context.packageName)
                )
                context.sendBroadcast(
                    Intent(MyApp.ACTION_CONTACTS_UPDATED)
                        .setPackage(context.packageName)
                )
            }
        }.start()
    }

    private fun findContactByPhoneRobust(db: ContactDatabaseHelper, phone: String): Contact? {
        // Try exact match first (if user saved the exact same string)
        db.getContactByPhone(phone)?.let { return it }

        // Fallback: digits-only comparison against all saved contacts
        val contacts = db.getAllContacts()
        for (c in contacts) {
            if (MyApp.normalizePhone(c.phone) == MyApp.normalizePhone(phone)) return c
        }
        return null
    }
}
