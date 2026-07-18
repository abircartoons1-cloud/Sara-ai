package com.example.data

import kotlinx.coroutines.flow.Flow

class SaraRepository(private val saraDao: SaraDao) {
    val activeUser: Flow<UserEntity?> = saraDao.getActiveUser()
    val messages: Flow<List<MessageEntity>> = saraDao.getAllMessages()
    val preferences: Flow<List<PreferenceEntity>> = saraDao.getAllPreferences()

    suspend fun insertUser(user: UserEntity) {
        saraDao.insertUser(user)
    }

    suspend fun clearUser() {
        saraDao.clearUser()
    }

    suspend fun insertMessage(sender: String, text: String, emotion: String = "calm") {
        saraDao.insertMessage(MessageEntity(sender = sender, text = text, emotion = emotion))
    }

    suspend fun clearMessages() {
        saraDao.clearMessages()
    }

    suspend fun getPreference(key: String): String? {
        return saraDao.getPreference(key)
    }

    suspend fun setPreference(key: String, value: String) {
        saraDao.insertPreference(PreferenceEntity(key = key, value = value))
    }
}
