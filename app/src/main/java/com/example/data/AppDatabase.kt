package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.data.dao.ClientDao
import com.example.data.dao.InvoiceDao
import com.example.data.dao.StoredItemDao
import com.example.data.model.Client
import com.example.data.model.Invoice
import com.example.data.model.InvoiceTypeConverters
import com.example.data.model.StoredItem

@Database(
    entities = [Client::class, StoredItem::class, Invoice::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(InvoiceTypeConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun clientDao(): ClientDao
    abstract fun storedItemDao(): StoredItemDao
    abstract fun invoiceDao(): InvoiceDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "invoice_builder_db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
