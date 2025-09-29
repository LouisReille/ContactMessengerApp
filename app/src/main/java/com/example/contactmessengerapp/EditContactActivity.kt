package com.example.contactmessengerapp

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar

class EditContactActivity : AppCompatActivity() {

    private lateinit var dbHelper: ContactDatabaseHelper
    private var contactId: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_contact)

        // ✅ Set up custom Toolbar
        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        val savedColor = MyApp.getToolbarColor(this)
        toolbar.setBackgroundColor(savedColor)

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.title_edit_contact)

        dbHelper = ContactDatabaseHelper(this)

        // Get contact ID
        contactId = intent.getIntExtra("contactId", -1)
        if (contactId == -1) {
            Toast.makeText(this, getString(R.string.msg_invalid_contact), Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val contact = dbHelper.getContactById(contactId)
        if (contact == null) {
            Toast.makeText(this, getString(R.string.msg_contact_not_found), Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val inputName = findViewById<EditText>(R.id.editName)
        val inputPhone = findViewById<EditText>(R.id.editPhone)
        val inputEmail = findViewById<EditText>(R.id.editEmail)
        val inputAddress = findViewById<EditText>(R.id.editAddress)
        val inputNotes = findViewById<EditText>(R.id.editNotes)
        val buttonUpdate = findViewById<Button>(R.id.buttonUpdate)

        // Pre-fill fields
        inputName.setText(contact.name)
        inputPhone.setText(contact.phone)
        inputEmail.setText(contact.email)
        inputAddress.setText(contact.address)
        inputNotes.setText(contact.notes)

        buttonUpdate.setOnClickListener {
            val name = inputName.text.toString().trim()
            val phone = inputPhone.text.toString().trim()
            val email = inputEmail.text.toString().trim()
            val address = inputAddress.text.toString().trim()
            val notes = inputNotes.text.toString().trim()

            if (name.isEmpty() || phone.isEmpty()) {
                Toast.makeText(this, getString(R.string.msg_name_phone_required), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val updatedContact = Contact(
                id = contactId,
                name = name,
                phone = phone,
                email = email,
                address = address,
                notes = notes
            )

            val rowsAffected = dbHelper.updateContact(updatedContact)
            if (rowsAffected > 0) {
                Toast.makeText(this, getString(R.string.msg_contact_updated), Toast.LENGTH_SHORT).show()
                finish()
            } else {
                Toast.makeText(this, getString(R.string.msg_update_failed), Toast.LENGTH_SHORT).show()
            }
        }
    }

    // ✅ Enable back button behavior
    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}
