package com.example.contactmessengerapp

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar

class AddContactActivity : AppCompatActivity() {

    private lateinit var dbHelper: ContactDatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_contact)

        //  Set up custom Toolbar
        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        val savedColor = MyApp.getToolbarColor(this)
        toolbar.setBackgroundColor(savedColor)

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.title_add_contact)

        dbHelper = ContactDatabaseHelper(this)

        val inputName = findViewById<EditText>(R.id.inputName)
        val inputPhone = findViewById<EditText>(R.id.inputPhone)
        val inputEmail = findViewById<EditText>(R.id.inputEmail)
        val inputAddress = findViewById<EditText>(R.id.inputAddress)
        val inputNotes = findViewById<EditText>(R.id.inputNotes)
        val buttonSave = findViewById<Button>(R.id.buttonSave)

        //  Set hints from strings.xml
        inputName.hint = getString(R.string.hint_name)
        inputPhone.hint = getString(R.string.hint_phone)
        inputEmail.hint = getString(R.string.hint_email)
        inputAddress.hint = getString(R.string.hint_address)
        inputNotes.hint = getString(R.string.hint_notes)
        buttonSave.text = getString(R.string.save_contact)

        buttonSave.setOnClickListener {
            val name = inputName.text.toString()
            val phone = inputPhone.text.toString()
            val email = inputEmail.text.toString()
            val address = inputAddress.text.toString()
            val notes = inputNotes.text.toString()

            if (name.isBlank() || phone.isBlank()) {
                Toast.makeText(this, getString(R.string.msg_name_phone_required), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val contact = Contact(
                name = name,
                phone = phone,
                email = email,
                address = address,
                notes = notes
            )

            val result = dbHelper.insertContact(contact)

            if (result != -1L) {
                Toast.makeText(this, getString(R.string.msg_contact_saved), Toast.LENGTH_SHORT).show()
                finish()
            } else {
                Toast.makeText(this, getString(R.string.msg_failed_save), Toast.LENGTH_SHORT).show()
            }
        }
    }

    //  Enable back button behavior
    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}
