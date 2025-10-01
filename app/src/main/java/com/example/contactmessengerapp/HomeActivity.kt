package com.example.contactmessengerapp

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.text.format.DateFormat
import android.view.Menu
import android.view.MenuItem
import android.graphics.Color
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView
import android.view.ContextThemeWrapper

class HomeActivity : AppCompatActivity() {

    private lateinit var toolbar: Toolbar
    private lateinit var bottomNav: BottomNavigationView
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: ContactSummaryAdapter
    private lateinit var dbHelper: ContactDatabaseHelper
    private lateinit var contactReceiver: BroadcastReceiver

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)
        val savedColor = MyApp.getToolbarColor(this)
        toolbar.setBackgroundColor(savedColor)
        supportActionBar?.setDisplayHomeAsUpEnabled(false)
        supportActionBar?.title = getString(R.string.home)

        recyclerView = findViewById(R.id.recyclerViewHome)
        recyclerView.layoutManager = LinearLayoutManager(this)

        bottomNav = findViewById(R.id.bottomNavigation)
        bottomNav.selectedItemId = R.id.nav_home
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> true
                R.id.nav_contacts -> {
                    startActivity(Intent(this, MainActivity::class.java))
                    finish()
                    true
                }
                R.id.nav_conversations -> {
                    startActivity(Intent(this, ConversationListActivity::class.java))
                    finish()
                    true
                }
                else -> false
            }
        }

        dbHelper = ContactDatabaseHelper(this)
        loadContactSummaries()

        // 🔁 Prepare receiver for contact updates
        contactReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                loadContactSummaries()
            }
        }
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    override fun onResume() {
        super.onResume()

        val filter = IntentFilter(MyApp.ACTION_CONTACTS_UPDATED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(contactReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(contactReceiver, filter)
        }

        loadContactSummaries()
    }

    override fun onPause() {
        super.onPause()
        try {
            unregisterReceiver(contactReceiver)
        } catch (_: IllegalArgumentException) {}
    }

    private fun loadContactSummaries() {
        val contacts = dbHelper.getAllContacts()

        val sorted = contacts.map { contact ->
            val messages = dbHelper.getMessagesForContact(contact.id)
            val lastTimestamp = messages.lastOrNull()?.timestamp
            Triple(contact.name, lastTimestamp, contact)
        }.sortedByDescending { it.second ?: 0L }  // 🔽 Most recent first

        val summaries = sorted.map { (name, timestamp, _) ->
            val formatted = timestamp?.let {
                val formatPattern = getString(R.string.date_format)  // 🔹 read from strings.xml
                DateFormat.format(formatPattern, it).toString()
            } ?: getString(R.string.no_messages)

            ContactSummary(name, formatted)
        }

        adapter = ContactSummaryAdapter(summaries)
        recyclerView.adapter = adapter
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        // Inflate the menu normally
        menuInflater.inflate(R.menu.menu_main, menu)

        // Force the text color of each item to black
        menu?.let {
            for (i in 0 until it.size()) {
                val item = it.getItem(i)
                val spannableTitle = android.text.SpannableString(item.title)
                spannableTitle.setSpan(
                    android.text.style.ForegroundColorSpan(
                        resources.getColor(R.color.black, theme)
                    ),
                    0,
                    spannableTitle.length,
                    0
                )
                item.title = spannableTitle
            }
        }

        return true
    }



    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        val color = when (item.itemId) {
            R.id.colorRed -> Color.RED
            R.id.colorGreen -> Color.GREEN
            R.id.colorBlue -> Color.BLUE
            else -> return super.onOptionsItemSelected(item)
        }

        toolbar.setBackgroundColor(color)
        saveColor(color)
        return true
    }

    private fun saveColor(color: Int) {
        val sharedPrefs = getSharedPreferences(MyApp.PREFS, MODE_PRIVATE)
        sharedPrefs.edit().putInt("toolbarColor", color).apply()
    }
}
