package com.example.data

import com.example.data.dao.ClientDao
import com.example.data.dao.InvoiceDao
import com.example.data.dao.StoredItemDao
import com.example.data.model.Client
import com.example.data.model.Invoice
import com.example.data.model.StoredItem
import kotlinx.coroutines.flow.Flow

class AppRepository(
    private val clientDao: ClientDao,
    private val storedItemDao: StoredItemDao,
    private val invoiceDao: InvoiceDao
) {
    // Client actions
    val allClients: Flow<List<Client>> = clientDao.getAllClients()
    suspend fun getClientById(id: Int): Client? = clientDao.getClientById(id)
    suspend fun insertClient(client: Client): Long = clientDao.insertClient(client)
    suspend fun updateClient(client: Client) = clientDao.updateClient(client)
    suspend fun deleteClient(id: Int) = clientDao.deleteClientById(id)

    // Stored items/inventory actions
    val allStoredItems: Flow<List<StoredItem>> = storedItemDao.getAllStoredItems()
    suspend fun getStoredItemById(id: Int): StoredItem? = storedItemDao.getStoredItemById(id)
    suspend fun insertStoredItem(item: StoredItem): Long = storedItemDao.insertStoredItem(item)
    suspend fun updateStoredItem(item: StoredItem) = storedItemDao.updateStoredItem(item)
    suspend fun deleteStoredItem(id: Int) = storedItemDao.deleteStoredItemById(id)

    // Invoice actions
    val allInvoices: Flow<List<Invoice>> = invoiceDao.getAllInvoices()
    fun getInvoicesByType(isQuotation: Boolean): Flow<List<Invoice>> = invoiceDao.getInvoicesByType(isQuotation)
    suspend fun getInvoiceById(id: Int): Invoice? = invoiceDao.getInvoiceById(id)
    suspend fun insertInvoice(invoice: Invoice): Long = invoiceDao.insertInvoice(invoice)
    suspend fun updateInvoice(invoice: Invoice) = invoiceDao.updateInvoice(invoice)
    suspend fun deleteInvoice(id: Int) = invoiceDao.deleteInvoiceById(id)
    suspend fun getNextInvoiceId(): Int = (invoiceDao.getMaxId() ?: 0) + 1
}
