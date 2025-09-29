package com.example.contactmessengerapp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView

class ConversationListActivity : AppCompatActivity() {

    companion object {
        const val ACTION_MESSAGES_UPDATED = "com.example.contactmessengerapp.ACTION_MESSAGES_UPDATED"
    }

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: ConversationListAdapter
    private lateinit var dbHelper: ContactDatabaseHelper
    private lateinit var emptyText: TextView
    private lateinit var bottomNav: BottomNavigationView

    private val refreshReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            loadActiveConversations()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_conversation_list)

        // Toolbar setup
        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        val savedColor = MyApp.getToolbarColor(this)
        toolbar.setBackgroundColor(savedColor)
        supportActionBar?.title = getString(R.string.title_conversations)
        supportActionBar?.setDisplayHomeAsUpEnabled(false)

        dbHelper = ContactDatabaseHelper(this)

        recyclerView = findViewById(R.id.recyclerViewConversations)
        emptyText = findViewById(R.id.emptyText)
        recyclerView.layoutManager = LinearLayoutManager(this)

        bottomNav = findViewById(R.id.bottomNavigation)
        bottomNav.selectedItemId = R.id.nav_conversations

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    val intent = Intent(this, HomeActivity::class.java)
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    startActivity(intent)
                    true
                }
                R.id.nav_contacts -> {
                    val intent = Intent(this, MainActivity::class.java)
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    startActivity(intent)
                    true
                }
                R.id.nav_conversations -> true
                else -> false
            }
        }

        loadActiveConversations()
    }

    override fun onResume() {
        super.onResume()
        loadActiveConversations()

        val filter = IntentFilter(ACTION_MESSAGES_UPDATED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(refreshReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(refreshReceiver, filter)
        }

        bottomNav.selectedItemId = R.id.nav_conversations
    }

    override fun onPause() {
        super.onPause()
        unregisterReceiver(refreshReceiver)
    }

    private fun loadActiveConversations() {
        val conversations: List<ContactWithUnread> = dbHelper.getContactsWithMessagesWithUnreadFlag()

        if (conversations.isEmpty()) {
            recyclerView.visibility = RecyclerView.GONE
            emptyText.visibility = TextView.VISIBLE
        } else {
            recyclerView.visibility = RecyclerView.VISIBLE
            emptyText.visibility = TextView.GONE
        }

        adapter = ConversationListAdapter(conversations) { contact ->
            val intent = Intent(this, ConversationActivity::class.java).apply {
                putExtra("contactId", contact.id)
                putExtra("contactName", contact.name)
                putExtra("phoneNumber", contact.phone)
            }
            startActivity(intent)
        }
        recyclerView.adapter = adapter
    }
}
