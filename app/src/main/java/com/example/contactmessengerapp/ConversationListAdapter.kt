package com.example.contactmessengerapp

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class ConversationListAdapter(
    private val conversations: List<ContactWithUnread>,
    private val onClick: (ContactWithUnread) -> Unit
) : RecyclerView.Adapter<ConversationListAdapter.ViewHolder>() {

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val textName: TextView = itemView.findViewById(R.id.textName)
        private val textMessage: TextView = itemView.findViewById(R.id.textPhone)
        private val unreadDot: View = itemView.findViewById(R.id.unreadDot)

        fun bind(contact: ContactWithUnread) {
            textName.text = contact.name
            textMessage.text = contact.lastMessage.ifEmpty { "No messages yet" }

            unreadDot.visibility = if (contact.hasUnread) View.VISIBLE else View.GONE

            itemView.setOnClickListener {
                onClick(contact)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_conversation, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(conversations[position])
    }

    override fun getItemCount(): Int = conversations.size
}
