package com.beuwant.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.beuwant.app.data.local.entity.XpTransaction
import kotlinx.coroutines.flow.Flow

@Dao
interface XpTransactionDao {
    /** Returns the new row id, or -1 if this reward already exists (duplicate ignored). */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(transaction: XpTransaction): Long

    @Query("SELECT * FROM xp_transactions ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<XpTransaction>>

    @Query("SELECT COALESCE(SUM(xpAmount), 0) FROM xp_transactions")
    suspend fun totalXp(): Int
}
