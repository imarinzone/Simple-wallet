package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "stacks")
data class StackEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val iconKey: String = StackPurpose.WALLET.key,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

enum class StackPurpose(val key: String, val label: String) {
    WALLET("WALLET", "Personal"),
    WORK("WORK", "Work"),
    TRAVEL("TRAVEL", "Travel"),
    IDENTITY("IDENTITY", "IDs"),
    SHOPPING("SHOPPING", "Shopping"),
    TRANSIT("TRANSIT", "Transit"),
    REWARDS("REWARDS", "Rewards");

    companion object {
        fun fromKey(key: String?): StackPurpose =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: WALLET
    }
}

enum class StackRailSide {
    LEFT,
    RIGHT
}
