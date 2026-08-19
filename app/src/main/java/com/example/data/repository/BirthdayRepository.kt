package com.example.data.repository

import com.example.data.db.BirthdayDao
import com.example.data.model.Birthday
import kotlinx.coroutines.flow.Flow

class BirthdayRepository(private val birthdayDao: BirthdayDao) {

    val activeBirthdays: Flow<List<Birthday>> = birthdayDao.getAllActiveBirthdays()
    val recycleBinBirthdays: Flow<List<Birthday>> = birthdayDao.getRecycleBinBirthdays()

    suspend fun getBirthdayById(id: Long): Birthday? = birthdayDao.getBirthdayById(id)

    suspend fun findByName(name: String): Birthday? = birthdayDao.findByName(name)

    fun searchActiveBirthdays(query: String): Flow<List<Birthday>> =
        birthdayDao.searchActiveBirthdays(query)

    suspend fun insertBirthday(birthday: Birthday): Long = birthdayDao.insertBirthday(birthday)

    suspend fun insertAll(birthdays: List<Birthday>): List<Long> = birthdayDao.insertAll(birthdays)

    suspend fun updateBirthday(birthday: Birthday) =
        birthdayDao.updateBirthday(birthday.copy(updatedAt = System.currentTimeMillis()))

    suspend fun moveToRecycleBin(id: Long) = birthdayDao.moveToRecycleBin(id)

    suspend fun moveAllToRecycleBin() = birthdayDao.moveAllToRecycleBin()

    suspend fun restoreFromRecycleBin(id: Long) = birthdayDao.restoreFromRecycleBin(id)

    suspend fun restoreMultiple(ids: List<Long>) = birthdayDao.restoreMultiple(ids)

    suspend fun deletePermanently(id: Long) = birthdayDao.deletePermanently(id)

    suspend fun deleteMultiplePermanently(ids: List<Long>) =
        birthdayDao.deleteMultiplePermanently(ids)

    suspend fun emptyRecycleBin() = birthdayDao.emptyRecycleBin()

    suspend fun setReminderEnabled(id: Long, isEnabled: Boolean) =
        birthdayDao.updateReminderStatus(id, isEnabled)
}
