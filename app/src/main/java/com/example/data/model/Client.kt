package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "clients")
data class Client(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val phone: String,
    val email: String,
    val address: String,
    val companyName: String = "",
    val notes: String = ""
) {
    // Return display string representing company and name
    fun getDisplayName(): String {
        return if (companyName.isNotBlank()) "$name ($companyName)" else name
    }
}
