package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CardDao {
    @Query("SELECT * FROM cards ORDER BY slotIndex ASC, createdAt DESC")
    fun getAllCards(): Flow<List<CardEntity>>

    @Query("SELECT * FROM cards WHERE id = :id LIMIT 1")
    fun getCardById(id: Long): Flow<CardEntity?>

    @Query("SELECT * FROM cards WHERE category = :category ORDER BY slotIndex ASC")
    fun getCardsByCategory(category: String): Flow<List<CardEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCard(card: CardEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCards(cards: List<CardEntity>)

    @Update
    suspend fun updateCard(card: CardEntity)

    @Update
    suspend fun updateCards(cards: List<CardEntity>)

    @Delete
    suspend fun deleteCard(card: CardEntity)

    @Query("DELETE FROM cards WHERE id = :id")
    suspend fun deleteCardById(id: Long)

    @Query("DELETE FROM cards")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM cards")
    suspend fun getCount(): Int

    @Query("SELECT COALESCE(MAX(slotIndex), -1) FROM cards WHERE stackId = :stackId")
    suspend fun getMaxSlotIndexInStack(stackId: Long): Int

    @Query("UPDATE cards SET stackId = :targetStackId, slotIndex = :newSlotIndex WHERE id = :cardId")
    suspend fun moveCardToStack(cardId: Long, targetStackId: Long, newSlotIndex: Int)

    @Query("UPDATE cards SET stackId = :toStackId WHERE stackId = :fromStackId")
    suspend fun reassignCardsBetweenStacks(fromStackId: Long, toStackId: Long)

    @Query("UPDATE cards SET isHidden = :isHidden WHERE id = :cardId")
    suspend fun setCardHidden(cardId: Long, isHidden: Boolean)
}
