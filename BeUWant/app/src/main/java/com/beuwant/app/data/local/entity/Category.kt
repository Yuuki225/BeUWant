package com.beuwant.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** Hex string such as "#78BCE8". */
    val color: String,
    /** Icon key resolved to an ImageVector in the UI layer. */
    val icon: String,
    val isDefault: Boolean = false,
)
