package com.example.xpay.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.bankSenderDataStore: DataStore<Preferences> by preferencesDataStore(name = "bank_sender_preferences")

class BankSenderRepository(private val context: Context) {

    private val selectedBankSendersKey = stringSetPreferencesKey("selected_bank_senders")

    val selectedSenders: Flow<Set<String>> = context.bankSenderDataStore.data
        .map { preferences ->
            preferences[selectedBankSendersKey] ?: emptySet()
        }

    suspend fun getSelectedSendersSync(): Set<String> {
        return context.bankSenderDataStore.data.first()[selectedBankSendersKey] ?: emptySet()
    }

    suspend fun setSelectedSenders(senders: Set<String>) {
        context.bankSenderDataStore.edit { preferences ->
            preferences[selectedBankSendersKey] = senders
        }
    }

    suspend fun toggleSender(sender: String, isSelected: Boolean) {
        context.bankSenderDataStore.edit { preferences ->
            val current = preferences[selectedBankSendersKey] ?: emptySet()
            val updated = if (isSelected) {
                current + sender
            } else {
                current - sender
            }
            preferences[selectedBankSendersKey] = updated
        }
    }
}
