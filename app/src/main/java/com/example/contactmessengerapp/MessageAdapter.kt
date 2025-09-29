package com.example.contactmessengerapp

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.*

data class Message(
    val content: String,
    val isSent: Boolean,
    val timestamp: Long
)

class MessageAdapter(private val context: Context, private val messages: List<Message>) : BaseAdapter() {

    private val formatter = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).apply {
        timeZone = TimeZone.getDefault()
    }

    override fun getCount(): Int = messages.size

    override fun getItem(position: Int): Any = messages[position]

    override fun getItemId(position: Int): Long = position.toLong()

    override fun getItemViewType(position: Int): Int {
        return if (messages[position].isSent) 1 else 0
    }

    override fun getViewTypeCount(): Int = 2

    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        val message = messages[position]
        val layoutId = if (message.isSent) {
            R.layout.item_message_sent
        } else {
            R.layout.item_message_received
        }

        // 🔒 Avoid convertView reuse for strict side correctness
        val view = LayoutInflater.from(context).inflate(layoutId, parent, false)

        val textMessage = view.findViewById<TextView>(R.id.textMessage)
        val textTime = view.findViewById<TextView>(R.id.textTimestamp)

        textMessage.text = message.content
        textTime.text = formatter.format(Date(message.timestamp))

        return view
    }
}
