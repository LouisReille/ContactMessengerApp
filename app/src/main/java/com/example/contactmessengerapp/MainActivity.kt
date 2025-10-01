package com.example.contactmessengerapp

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.provider.Telephony
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {

    private lateinit var dbHelper: ContactDatabaseHelper
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: ContactAdapter
    private lateinit var toolbar: Toolbar
    private lateinit var bottomNav: BottomNavigationView
    private lateinit var contactsUpdateReceiver: BroadcastReceiver

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)
        toolbar.setBackgroundColor(MyApp.getToolbarColor(this))
        supportActionBar?.setDisplayHomeAsUpEnabled(false)
        supportActionBar?.title = getString(R.string.contacts)

        val buttonAddContact = findViewById<Button>(R.id.buttonAddContact)
        recyclerView = findViewById(R.id.recyclerViewContacts)
        dbHelper = ContactDatabaseHelper(this)
        recyclerView.layoutManager = LinearLayoutManager(this)

        buttonAddContact.setOnClickListener {
            startActivity(Intent(this, AddContactActivity::class.java))
        }

        bottomNav = findViewById(R.id.bottomNavigation)
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    startActivity(Intent(this, HomeActivity::class.java))
                    finish()
                    true
                }
                R.id.nav_contacts -> true
                R.id.nav_conversations -> {
                    startActivity(Intent(this, ConversationListActivity::class.java))
                    finish()
                    true
                }
                else -> false
            }
        }

        // 🔔 Prepare receiver for contact updates
        contactsUpdateReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                loadContacts()
            }
        }

        checkAndRequestDefaultSmsApp()
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    override fun onResume() {
        super.onResume()
        bottomNav.selectedItemId = R.id.nav_contacts

        val sharedPrefs = getSharedPreferences(MyApp.PREFS, MODE_PRIVATE)
        val shouldShow = sharedPrefs.getBoolean(MyApp.KEY_SHOW_TOAST, false)
        if (shouldShow) {
            val last = sharedPrefs.getLong(MyApp.KEY_LAST_PAUSE, 0L)
            if (last != 0L) {
                val formatted = java.text.DateFormat.getDateTimeInstance().format(last)
                Toast.makeText(
                    this,
                    getString(R.string.msg_last_backgrounded, formatted),
                    Toast.LENGTH_LONG
                ).show()
            }
            sharedPrefs.edit().putBoolean(MyApp.KEY_SHOW_TOAST, false).apply()
        }

        val filter = IntentFilter(MyApp.ACTION_CONTACTS_UPDATED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(contactsUpdateReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(contactsUpdateReceiver, filter)
        }

        loadContacts()
    }

    override fun onPause() {
        super.onPause()
        try {
            unregisterReceiver(contactsUpdateReceiver)
        } catch (_: IllegalArgumentException) {}
    }

    private fun loadContacts() {
        val contacts = dbHelper.getAllContacts()

        adapter = ContactAdapter(contacts) { contact ->
            val intent = Intent(this, ContactDetailsActivity::class.java).apply {
                putExtra("contactId", contact.id)
            }
            startActivity(intent)
        }

        recyclerView.adapter = adapter
    }

    private fun checkAndRequestDefaultSmsApp() {
        val defaultSmsApp = Telephony.Sms.getDefaultSmsPackage(this)
        if (defaultSmsApp != packageName) {
            val prefs = getSharedPreferences(MyApp.PREFS, MODE_PRIVATE)
            val alreadyAsked = prefs.getBoolean("askedDefaultSms", false)

            if (!alreadyAsked) {
                val intent = Intent(Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT)
                intent.putExtra(Telephony.Sms.Intents.EXTRA_PACKAGE_NAME, packageName)
                startActivity(intent)
                prefs.edit().putBoolean("askedDefaultSms", true).apply()
            }
        }
    }
}
