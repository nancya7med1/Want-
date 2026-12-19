package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ResearchDao {
    // Accounts
    @Query("SELECT * FROM test_accounts ORDER BY createdAt ASC")
    fun observeAccounts(): Flow<List<TestAccountEntity>>

    @Query("SELECT * FROM test_accounts ORDER BY createdAt ASC")
    suspend fun getAccountsOnce(): List<TestAccountEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: TestAccountEntity): Long

    @Update
    suspend fun updateAccount(account: TestAccountEntity)

    @Query("DELETE FROM test_accounts WHERE id = :id")
    suspend fun deleteAccountById(id: Long)

    // Status Posts
    @Query("SELECT * FROM status_posts ORDER BY postedAt DESC")
    fun observeStatusPosts(): Flow<List<StatusPostEntity>>

    @Query("SELECT * FROM status_posts ORDER BY postedAt DESC")
    suspend fun getStatusPostsOnce(): List<StatusPostEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStatusPost(post: StatusPostEntity): Long

    // Status Events
    @Query("SELECT * FROM status_events ORDER BY viewTimestamp DESC")
    fun observeEvents(): Flow<List<StatusEventEntity>>

    @Query("SELECT * FROM status_events ORDER BY viewTimestamp DESC")
    suspend fun getEventsOnce(): List<StatusEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: StatusEventEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvents(events: List<StatusEventEntity>)

    @Update
    suspend fun updateEvents(events: List<StatusEventEntity>)

    @Query("DELETE FROM status_events WHERE id = :id")
    suspend fun deleteEventById(id: Long)

    // Network Observations
    @Query("SELECT * FROM network_observations ORDER BY timestamp DESC")
    fun observeNetworkObservations(): Flow<List<NetworkObservationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNetworkObservation(observation: NetworkObservationEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNetworkObservations(observations: List<NetworkObservationEntity>)

    @Query("DELETE FROM network_observations WHERE id = :id")
    suspend fun deleteNetworkObservationById(id: Long)

    // Secure Wipe Helpers
    @Query("DELETE FROM status_events")
    suspend fun clearEvents()

    @Query("DELETE FROM status_posts")
    suspend fun clearStatusPosts()

    @Query("DELETE FROM test_accounts")
    suspend fun clearAccounts()

    @Query("DELETE FROM network_observations")
    suspend fun clearNetworkObservations()
}
