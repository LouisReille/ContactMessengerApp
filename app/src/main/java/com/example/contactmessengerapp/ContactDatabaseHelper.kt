package com.example.contactmessengerapp

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Log


class ContactDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "contacts.db"
        private const val DATABASE_VERSION = 4

        const val TABLE_CONTACTS = "contacts"
        const val COLUMN_ID = "id"
        const val COLUMN_NAME = "name"
        const val COLUMN_PHONE = "phone"
        const val COLUMN_EMAIL = "email"
        const val COLUMN_ADDRESS = "address"
        const val COLUMN_NOTES = "notes"

        const val TABLE_MESSAGES = "messages"
        const val COLUMN_MESSAGE_ID = "id"
        const val COLUMN_CONTACT_ID = "contact_id"
        const val COLUMN_CONTENT = "content"
        const val COLUMN_IS_SENT = "is_sent"
        const val COLUMN_TIMESTAMP = "timestamp"
        const val COLUMN_IS_READ = "is_read"
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createContacts = """
            CREATE TABLE $TABLE_CONTACTS (
                $COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_NAME TEXT,
                $COLUMN_PHONE TEXT,
                $COLUMN_EMAIL TEXT,
                $COLUMN_ADDRESS TEXT,
                $COLUMN_NOTES TEXT
            );
        """.trimIndent()

        val createMessages = """
            CREATE TABLE $TABLE_MESSAGES (
                $COLUMN_MESSAGE_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_CONTACT_ID INTEGER,
                $COLUMN_CONTENT TEXT,
                $COLUMN_IS_SENT INTEGER,
                $COLUMN_TIMESTAMP INTEGER,
                $COLUMN_IS_READ INTEGER DEFAULT 0,
                FOREIGN KEY($COLUMN_CONTACT_ID) REFERENCES $TABLE_CONTACTS($COLUMN_ID)
            );
        """.trimIndent()

        db.execSQL(createContacts)
        db.execSQL(createMessages)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 4) {
            db.execSQL("ALTER TABLE $TABLE_MESSAGES ADD COLUMN $COLUMN_IS_READ INTEGER DEFAULT 0")
        }
    }

    fun insertContact(contact: Contact): Long {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_NAME, contact.name)
            put(COLUMN_PHONE, contact.phone)
            put(COLUMN_EMAIL, contact.email)
            put(COLUMN_ADDRESS, contact.address)
            put(COLUMN_NOTES, contact.notes)
        }
        return db.insert(TABLE_CONTACTS, null, values)
    }

    fun getContactByPhone(phone: String): Contact? {
        val db = readableDatabase
        val cursor = db.query(TABLE_CONTACTS, null, "$COLUMN_PHONE = ?", arrayOf(phone), null, null, null)
        var contact: Contact? = null
        if (cursor.moveToFirst()) {
            contact = cursorToContact(cursor)
        }
        cursor.close()
        return contact
    }

    fun getAllContacts(): List<Contact> {
        val contacts = mutableListOf<Contact>()
        val db = readableDatabase
        val cursor = db.query(TABLE_CONTACTS, null, null, null, null, null, "$COLUMN_NAME ASC")

        with(cursor) {
            while (moveToNext()) {
                contacts.add(cursorToContact(this))
            }
            close()
        }
        return contacts
    }
    fun getLastMessagesForContact(contactId: Int, limit: Int = 15): List<Message> {
        val messages = mutableListOf<Message>()
        val db = readableDatabase

        val query = """
        SELECT content, is_sent, timestamp 
        FROM messages 
        WHERE contact_id = ? 
        ORDER BY timestamp DESC 
        LIMIT ?
    """

        val cursor = db.rawQuery(query, arrayOf(contactId.toString(), limit.toString()))

        if (cursor.moveToFirst()) {
            do {
                val content = cursor.getString(0)
                val isSent = cursor.getInt(1) == 1
                val timestamp = cursor.getLong(2)
                messages.add(Message(content, isSent, timestamp))
            } while (cursor.moveToNext())
        }
        cursor.close()

        // Reverse to show oldest first (so the newest is at the bottom)
        return messages.reversed()
    }

    fun getContactIdByPhoneNumber(phone: String): Int {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT id FROM contacts WHERE phone = ?", arrayOf(phone))
        val id = if (cursor.moveToFirst()) cursor.getInt(0) else -1
        cursor.close()
        return id
    }



    fun getContactById(id: Int): Contact? {
        val db = readableDatabase
        val cursor = db.query(TABLE_CONTACTS, null, "$COLUMN_ID = ?", arrayOf(id.toString()), null, null, null)
        var contact: Contact? = null
        if (cursor.moveToFirst()) {
            contact = cursorToContact(cursor)
        }
        cursor.close()
        return contact
    }

    fun deleteContact(id: Int): Int {
        val db = writableDatabase
        return db.delete(TABLE_CONTACTS, "$COLUMN_ID = ?", arrayOf(id.toString()))
    }

    fun updateContact(contact: Contact): Int {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_NAME, contact.name)
            put(COLUMN_PHONE, contact.phone)
            put(COLUMN_EMAIL, contact.email)
            put(COLUMN_ADDRESS, contact.address)
            put(COLUMN_NOTES, contact.notes)
        }
        return db.update(TABLE_CONTACTS, values, "$COLUMN_ID = ?", arrayOf(contact.id.toString()))
    }

    fun insertMessage(
        contactId: Int,
        content: String,
        isSent: Boolean,
        timestamp: Long = System.currentTimeMillis()
    ): Long {
        val db = writableDatabase

        // Check if this message already exists in the DB with opposite direction in last 30s
        val conflictWindow = timestamp - 30_000
        val cursor = db.query(
            TABLE_MESSAGES,
            arrayOf(COLUMN_MESSAGE_ID, COLUMN_IS_SENT, COLUMN_TIMESTAMP),
            "$COLUMN_CONTACT_ID = ? AND $COLUMN_CONTENT = ? AND $COLUMN_TIMESTAMP > ?",
            arrayOf(contactId.toString(), content, conflictWindow.toString()),
            null, null, null
        )

        var conflictId: Int? = null
        var conflictDirection: Boolean? = null

        if (cursor.moveToFirst()) {
            conflictId = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_MESSAGE_ID))
            conflictDirection = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_IS_SENT)) == 1
        }
        cursor.close()

        if (conflictId != null && conflictDirection != null) {
            if (!isSent && conflictDirection) {
                // Flip wrongly marked as sent → now update as received
                val values = ContentValues().apply {
                    put(COLUMN_IS_SENT, 0)
                    put(COLUMN_TIMESTAMP, timestamp)
                    put(COLUMN_IS_READ, 0)
                }
                db.update(TABLE_MESSAGES, values, "$COLUMN_MESSAGE_ID = ?", arrayOf(conflictId.toString()))
                Log.d("MSG_TRACE", "🔁 DB CORRECTION: flipped [sent ➝ received] for \"$content\" at $timestamp")
                return conflictId.toLong()
            }

            if (isSent && !conflictDirection) {
                // Already stored as received, don't save sent
                Log.d("MSG_TRACE", "⚠️ Sent skipped: message already exists as received")
                return -1L
            }
        }

        // Insert normally
        val values = ContentValues().apply {
            put(COLUMN_CONTACT_ID, contactId)
            put(COLUMN_CONTENT, content)
            put(COLUMN_IS_SENT, if (isSent) 1 else 0)
            put(COLUMN_TIMESTAMP, timestamp)
            put(COLUMN_IS_READ, if (isSent) 1 else 0)
        }
        val resultId = db.insert(TABLE_MESSAGES, null, values)
        Log.d("MSG_TRACE", "📝 INSERTED: ${if (isSent) "SENT" else "RECEIVED"} \"$content\" for $contactId at $timestamp")
        return resultId
    }


    fun getMessagesForContact(contactId: Int): List<Message> {
        val messages = mutableListOf<Message>()
        val db = readableDatabase
        val cursor = db.query(
            TABLE_MESSAGES,
            null,
            "$COLUMN_CONTACT_ID = ?",
            arrayOf(contactId.toString()),
            null,
            null,
            "$COLUMN_TIMESTAMP ASC"
        )

        with(cursor) {
            while (moveToNext()) {
                messages.add(
                    Message(
                        content = safeGetString(COLUMN_CONTENT),
                        isSent = safeGetInt(COLUMN_IS_SENT) == 1,
                        timestamp = safeGetLong(COLUMN_TIMESTAMP)
                    )
                )
            }
            close()
        }
        return messages
    }

    fun getContactsWithMessagesWithUnreadFlag(): List<ContactWithUnread> {
        val contacts = mutableListOf<ContactWithUnread>()
        val db = readableDatabase

        val query = """
            SELECT c.*, 
                EXISTS (
                    SELECT 1 FROM $TABLE_MESSAGES m 
                    WHERE m.$COLUMN_CONTACT_ID = c.$COLUMN_ID 
                    AND m.$COLUMN_IS_SENT = 0 AND m.$COLUMN_IS_READ = 0
                ) AS has_unread,
                (
                    SELECT m.$COLUMN_CONTENT FROM $TABLE_MESSAGES m 
                    WHERE m.$COLUMN_CONTACT_ID = c.$COLUMN_ID 
                    ORDER BY m.$COLUMN_TIMESTAMP DESC LIMIT 1
                ) AS last_message
            FROM $TABLE_CONTACTS c
            WHERE EXISTS (
                SELECT 1 FROM $TABLE_MESSAGES m 
                WHERE m.$COLUMN_CONTACT_ID = c.$COLUMN_ID
            )
            ORDER BY (
                SELECT MAX(m.$COLUMN_TIMESTAMP) 
                FROM $TABLE_MESSAGES m 
                WHERE m.$COLUMN_CONTACT_ID = c.$COLUMN_ID
            ) DESC
        """.trimIndent()

        val cursor = db.rawQuery(query, null)
        with(cursor) {
            while (moveToNext()) {
                contacts.add(
                    ContactWithUnread(
                        id = safeGetInt(COLUMN_ID),
                        name = safeGetString(COLUMN_NAME),
                        phone = safeGetString(COLUMN_PHONE),
                        email = safeGetString(COLUMN_EMAIL),
                        address = safeGetString(COLUMN_ADDRESS),
                        notes = safeGetString(COLUMN_NOTES),
                        lastMessage = safeGetString("last_message"),
                        hasUnread = safeGetInt("has_unread") == 1
                    )
                )
            }
            close()
        }
        return contacts
    }

    fun markMessagesAsRead(contactId: Int) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_IS_READ, 1)
        }
        db.update(
            TABLE_MESSAGES,
            values,
            "$COLUMN_CONTACT_ID = ? AND $COLUMN_IS_SENT = 0 AND $COLUMN_IS_READ = 0",
            arrayOf(contactId.toString())
        )
    }

    private fun cursorToContact(cursor: Cursor): Contact {
        return Contact(
            id = cursor.safeGetInt(COLUMN_ID),
            name = cursor.safeGetString(COLUMN_NAME),
            phone = cursor.safeGetString(COLUMN_PHONE),
            email = cursor.safeGetString(COLUMN_EMAIL),
            address = cursor.safeGetString(COLUMN_ADDRESS),
            notes = cursor.safeGetString(COLUMN_NOTES)
        )
    }

    private fun Cursor.safeGetString(columnName: String): String {
        val index = getColumnIndex(columnName)
        return if (index != -1 && !isNull(index)) getString(index) else ""
    }

    private fun Cursor.safeGetInt(columnName: String): Int {
        val index = getColumnIndex(columnName)
        return if (index != -1 && !isNull(index)) getInt(index) else 0
    }

    private fun Cursor.safeGetLong(columnName: String): Long {
        val index = getColumnIndex(columnName)
        return if (index != -1 && !isNull(index)) getLong(index) else 0L
    }
}
