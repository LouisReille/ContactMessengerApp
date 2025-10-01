package com.example.contactmessengerapp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.telephony.SmsManager
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar

class ConversationActivity : AppCompatActivity() {

    companion object {
        const val ACTION_MESSAGES_UPDATED = "com.example.contactmessengerapp.ACTION_MESSAGES_UPDATED"
        const val ACTION_NEW_MESSAGE = "com.example.contactmessengerapp.ACTION_NEW_MESSAGE"
    }

    private var contactId: Int = -1
    private lateinit var phoneNumber: String
    private lateinit var contactName: String

    private lateinit var dbHelper: ContactDatabaseHelper
    private lateinit var messageAdapter: MessageAdapter
    private val messages = mutableListOf<Message>()

    private lateinit var listView: ListView
    private lateinit var inputMessage: EditText
    private lateinit var toolbar: Toolbar

    private lateinit var updateReceiver: BroadcastReceiver

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_conversation)

        toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)
        val savedColor = MyApp.getToolbarColor(this)
        toolbar.setBackgroundColor(savedColor)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        contactId = intent.getIntExtra("contactId", -1)
        contactName = intent.getStringExtra("contactName") ?: ""
        phoneNumber = intent.getStringExtra("phoneNumber") ?: ""
        if (contactId == -1 || phoneNumber.isBlank()) {
            Toast.makeText(this, getString(R.string.msg_invalid_contact), Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        supportActionBar?.title = contactName
        dbHelper = ContactDatabaseHelper(this)

        Thread {
            dbHelper.markMessagesAsRead(contactId)
            sendBroadcast(Intent(ACTION_MESSAGES_UPDATED).setPackage(packageName))
        }.start()

        listView = findViewById(R.id.listViewMessages)
        inputMessage = findViewById(R.id.inputMessage)
        val buttonSend = findViewById<Button>(R.id.buttonSend)

        messageAdapter = MessageAdapter(this, messages)
        listView.adapter = messageAdapter
        loadMessagesFromDB()

        buttonSend.setOnClickListener {
            val text = inputMessage.text.toString().trim()
            if (text.isNotEmpty()) {
                val normalized = MyApp.normalizePhone(phoneNumber)
                if (normalized.isEmpty()) {
                    Toast.makeText(this, getString(R.string.msg_invalid_phone), Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                val timestamp = System.currentTimeMillis()

                OutgoingEchoGuard.addPending(phoneNumber, text, timestamp)
                Log.d("MSG_TRACE", "Send clicked → addPending($phoneNumber, \"$text\", $timestamp)")

                try {
                    val smsManager = getSystemService(SmsManager::class.java)
                    if (smsManager != null) {
                        // Normal send path
                        val parts = smsManager.divideMessage(text)
                        smsManager.sendMultipartTextMessage(phoneNumber, null, parts, null, null)
                    } else {
                        // Emulator without SMS service
                        Log.w("MSG_TRACE", "⚠️ SmsManager is null → emulator probably doesn't support sending")
                        Toast.makeText(
                            this,
                            getString(R.string.msg_emulator_no_sms),
                            Toast.LENGTH_LONG
                        ).show()

                    }

                    // Always insert locally so conversation works
                    Thread {
                        dbHelper.insertMessage(contactId, text, isSent = true, timestamp = timestamp)
                        Log.d("MSG_TRACE", "Sent message INSERTED into DB: [contactId=$contactId] \"$text\" at $timestamp")
                        runOnUiThread {
                            messages.add(Message(text, isSent = true, timestamp = timestamp))
                            messageAdapter.notifyDataSetChanged()
                            inputMessage.text.clear()
                            listView.smoothScrollToPosition(messages.size - 1)
                        }
                        sendBroadcast(Intent(ACTION_MESSAGES_UPDATED).setPackage(packageName))
                    }.start()
                } catch (e: Exception) {
                    Toast.makeText(this, "SMS failed: ${e.message}", Toast.LENGTH_SHORT).show()
                    Log.e("MSG_TRACE", "❌ Failed to send SMS to [$phoneNumber]", e)
                }
            }
        }

        updateReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                val updatedContactId = intent?.getIntExtra("contactId", -1)
                if (updatedContactId == contactId) {
                    Thread {
                        dbHelper.markMessagesAsRead(contactId)
                        val dbMessages = dbHelper.getMessagesForContact(contactId)
                        runOnUiThread {
                            messages.clear()
                            messages.addAll(dbMessages)
                            messageAdapter.notifyDataSetChanged()
                            if (messages.isNotEmpty()) {
                                listView.smoothScrollToPosition(messages.size - 1)
                            }
                        }
                    }.start()
                }
            }
        }

        registerReceiver(
            updateReceiver,
            IntentFilter(ACTION_NEW_MESSAGE),
            Context.RECEIVER_NOT_EXPORTED
        )
    }

    private fun loadMessagesFromDB() {
        Thread {
            val dbMessages = dbHelper.getMessagesForContact(contactId)
            runOnUiThread {
                messages.clear()
                messages.addAll(dbMessages)
                messageAdapter.notifyDataSetChanged()
                if (messages.isNotEmpty()) {
                    listView.smoothScrollToPosition(messages.size - 1)
                }
            }
        }.start()
    }

    override fun onDestroy() {
        super.onDestroy()
        try { unregisterReceiver(updateReceiver) } catch (_: IllegalArgumentException) {}
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}
