package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StackDao {
    @Query("SELECT * FROM stacks ORDER BY sortOrder ASC, id ASC")
    fun getAllStacks(): Flow<List<StackEntity>>

    @Query("SELECT * FROM stacks ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllStacksSync(): List<StackEntity>

    @Query("SELECT * FROM stacks WHERE id = :id LIMIT 1")
    suspend fun getStackById(id: Long): StackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStack(stack: StackEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStacks(stacks: List<StackEntity>)

    @Update
    suspend fun updateStack(stack: StackEntity)

    @Update
    suspend fun updateStacks(stacks: List<StackEntity>)

    @Delete
    suspend fun deleteStack(stack: StackEntity)

    @Query("DELETE FROM stacks WHERE id = :id")
    suspend fun deleteStackById(id: Long)

    @Query("SELECT COUNT(*) FROM stacks")
    suspend fun getStackCount(): Int

    @Query("SELECT MAX(sortOrder) FROM stacks")
    suspend fun getMaxSortOrder(): Int?
}
