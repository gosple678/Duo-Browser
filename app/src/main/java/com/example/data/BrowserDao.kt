package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profiles ORDER BY createdAt ASC, id ASC")
    fun observeAll(): Flow<List<ProfileEntity>>

    @Query("SELECT * FROM profiles ORDER BY createdAt ASC, id ASC")
    suspend fun getAllOnce(): List<ProfileEntity>

    @Query("SELECT * FROM profiles WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(profile: ProfileEntity): Long

    @Update
    suspend fun update(profile: ProfileEntity)

    @Query("DELETE FROM profiles WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface TabDao {
    @Query("SELECT * FROM tabs ORDER BY isPinned DESC, position ASC, id ASC")
    fun observeAll(): Flow<List<TabEntity>>

    @Query("SELECT * FROM tabs ORDER BY isPinned DESC, position ASC, id ASC")
    suspend fun getAllOnce(): List<TabEntity>

    @Query("SELECT * FROM tabs WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): TabEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(tab: TabEntity): Long

    @Update
    suspend fun update(tab: TabEntity)

    @Query("UPDATE tabs SET profileId = :newProfileId WHERE id = :tabId")
    suspend fun assignProfile(tabId: Long, newProfileId: Long)

    @Query("UPDATE tabs SET isPinned = :pinned WHERE id = :tabId")
    suspend fun setPinned(tabId: Long, pinned: Boolean)

    @Query("UPDATE tabs SET profileId = :fallbackProfileId WHERE profileId = :deletedProfileId")
    suspend fun reassignAllFromProfile(deletedProfileId: Long, fallbackProfileId: Long)

    @Query("UPDATE tabs SET url = :url, title = :title, lastAccessedAt = :timestamp WHERE id = :tabId")
    suspend fun updateNavigation(tabId: Long, url: String, title: String, timestamp: Long = System.currentTimeMillis())

    @Query("DELETE FROM tabs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM tabs WHERE isPinned = 0")
    suspend fun deleteUnpinned()

    @Query("DELETE FROM tabs")
    suspend fun deleteAll()
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    suspend fun getAllOnce(): List<BookmarkEntity>

    @Query("SELECT * FROM bookmarks WHERE url = :url AND profileId = :profileId LIMIT 1")
    suspend fun findByUrlAndProfile(url: String, profileId: Long): BookmarkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bookmark: BookmarkEntity): Long

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY visitedAt DESC LIMIT 250")
    fun observeRecent(): Flow<List<HistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: HistoryEntity): Long

    @Query("DELETE FROM history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM history WHERE profileId = :profileId")
    suspend fun deleteByProfile(profileId: Long)

    @Query("DELETE FROM history")
    suspend fun deleteAll()
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY createdAt DESC LIMIT 150")
    fun observeAll(): Flow<List<DownloadEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(download: DownloadEntity): Long

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM downloads")
    suspend fun deleteAll()
}

@Dao
interface QuickDialDao {
    @Query("SELECT * FROM quick_dials ORDER BY createdAt ASC, id ASC")
    fun observeAll(): Flow<List<QuickDialEntity>>

    @Query("SELECT * FROM quick_dials WHERE profileId = :profileId ORDER BY createdAt ASC, id ASC")
    suspend fun getByProfileOnce(profileId: Long): List<QuickDialEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(dial: QuickDialEntity): Long

    @Query("DELETE FROM quick_dials WHERE id = :id")
    suspend fun deleteById(id: Long)
}
