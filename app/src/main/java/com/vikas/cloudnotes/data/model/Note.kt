package com.vikas.cloudnotes.data.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class Note(
    @DocumentId
    val id: String = "",
    val title: String = "",
    val content: String = "",
    val userId: String = "",
    @ServerTimestamp
    val createdAt: Date? = null,
    @ServerTimestamp
    val updatedAt: Date? = null,
    val isDeleted: Boolean = false
) {
    // No-argument constructor for Firestore
    constructor() : this("", "", "", "", null, null, false)
}
