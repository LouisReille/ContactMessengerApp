package com.example.contactmessengerapp

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar

class ContactDetailsActivity : AppCompatActivity() {

    private lateinit var dbHelper: ContactDatabaseHelper
    private var contactId: Int = -1
    private lateinit var contactName: String
    private lateinit var phoneNumber: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_contact_details)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        val savedColor = MyApp.getToolbarColor(this)
        toolbar.setBackgroundColor(savedColor)

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.title_contact_details)

        dbHelper = ContactDatabaseHelper(this)
        contactId = intent.getIntExtra("contactId", -1)
        if (contactId == -1) {
            Toast.makeText(this, getString(R.string.msg_invalid_contact), Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val buttonEdit = findViewById<Button>(R.id.buttonEdit)
        val buttonDelete = findViewById<Button>(R.id.buttonDelete)

        buttonEdit.setOnClickListener {
            val intent = Intent(this, EditContactActivity::class.java).apply {
                putExtra("contactId", contactId)
            }
            startActivity(intent)
        }

        buttonDelete.setOnClickListener {
            val deleted = dbHelper.deleteContact(contactId)
            if (deleted > 0) {
                Toast.makeText(this, getString(R.string.msg_contact_deleted), Toast.LENGTH_SHORT).show()
                finish()
            } else {
                Toast.makeText(this, getString(R.string.msg_failed_delete), Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadContactDetails()
    }

    private fun loadContactDetails() {
        val contact = dbHelper.getContactById(contactId)
        if (contact == null) {
            Toast.makeText(this, getString(R.string.msg_contact_not_found), Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        contactName = contact.name
        phoneNumber = contact.phone

        findViewById<TextView>(R.id.textName).text = contact.name
        findViewById<TextView>(R.id.textPhone).text = getString(R.string.label_phone_with_value, contact.phone)
        findViewById<TextView>(R.id.textEmail).text = getString(R.string.label_email_with_value, contact.email)
        findViewById<TextView>(R.id.textAddress).text = getString(R.string.label_address_with_value, contact.address)
        findViewById<TextView>(R.id.textNotes).text = getString(R.string.label_notes_with_value, contact.notes)
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.contact_details_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_send_message -> {
                val intent = Intent(this, ConversationActivity::class.java).apply {
                    putExtra("contactId", contactId)
                    putExtra("contactName", contactName)
                    putExtra("phoneNumber", phoneNumber)
                }
                startActivity(intent)
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}
