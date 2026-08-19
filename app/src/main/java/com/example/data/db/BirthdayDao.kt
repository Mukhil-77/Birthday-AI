package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.Birthday
import kotlinx.coroutines.flow.Flow

@Dao
interface BirthdayDao {

    @Query("SELECT * FROM birthdays WHERE isDeleted = 0 ORDER BY birthMonth ASC, birthDay ASC")
    fun getAllActiveBirthdays(): Flow<List<Birthday>>

    @Query("SELECT * FROM birthdays WHERE isDeleted = 1 ORDER BY updatedAt DESC")
    fun getRecycleBinBirthdays(): Flow<List<Birthday>>

    @Query("SELECT * FROM birthdays WHERE id = :id LIMIT 1")
    suspend fun getBirthdayById(id: Long): Birthday?

    @Query("SELECT * FROM birthdays WHERE isDeleted = 0 AND LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun findByName(name: String): Birthday?

    @Query("SELECT * FROM birthdays WHERE isDeleted = 0 AND LOWER(name) LIKE '%' || LOWER(:query) || '%'")
    fun searchActiveBirthdays(query: String): Flow<List<Birthday>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBirthday(birthday: Birthday): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(birthdays: List<Birthday>): List<Long>

    @Update
    suspend fun updateBirthday(birthday: Birthday)

    @Query("UPDATE birthdays SET isDeleted = 1, updatedAt = :timestamp WHERE id = :id")
    suspend fun moveToRecycleBin(id: Long, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE birthdays SET isDeleted = 1, updatedAt = :timestamp WHERE isDeleted = 0")
    suspend fun moveAllToRecycleBin(timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE birthdays SET isDeleted = 0, updatedAt = :timestamp WHERE id = :id")
    suspend fun restoreFromRecycleBin(id: Long, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE birthdays SET isDeleted = 0, updatedAt = :timestamp WHERE id IN (:ids)")
    suspend fun restoreMultiple(ids: List<Long>, timestamp: Long = System.currentTimeMillis())

    @Query("DELETE FROM birthdays WHERE id = :id")
    suspend fun deletePermanently(id: Long)

    @Query("DELETE FROM birthdays WHERE id IN (:ids)")
    suspend fun deleteMultiplePermanently(ids: List<Long>)

    @Query("DELETE FROM birthdays WHERE isDeleted = 1")
    suspend fun emptyRecycleBin()

    @Query("UPDATE birthdays SET isReminderEnabled = :isEnabled, updatedAt = :timestamp WHERE id = :id")
    suspend fun updateReminderStatus(id: Long, isEnabled: Boolean, timestamp: Long = System.currentTimeMillis())
}
