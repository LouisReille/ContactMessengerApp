package com.example.contactmessengerapp

data class ContactWithUnread(
    val id: Int,
    val name: String,
    val phone: String,
    val email: String,
    val address: String,
    val notes: String,
    val hasUnread: Boolean,
    val lastMessage: String = ""
)
