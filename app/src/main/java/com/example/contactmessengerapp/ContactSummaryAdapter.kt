package com.example.contactmessengerapp

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class ContactSummaryAdapter(private val items: List<ContactSummary>) :
    RecyclerView.Adapter<ContactSummaryAdapter.SummaryViewHolder>() {

    class SummaryViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val nameText: TextView = view.findViewById(R.id.textName)
        val timeText: TextView = view.findViewById(R.id.textLastMessage)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SummaryViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_contact_summary, parent, false)
        return SummaryViewHolder(view)
    }

    override fun onBindViewHolder(holder: SummaryViewHolder, position: Int) {
        val item = items[position]
        holder.nameText.text = item.name
        holder.timeText.text = item.lastMessageTime
    }

    override fun getItemCount(): Int = items.size
}
