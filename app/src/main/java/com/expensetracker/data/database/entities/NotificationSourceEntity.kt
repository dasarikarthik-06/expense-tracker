package com.expensetracker.data.database.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.expensetracker.domain.model.SourceType

@Entity(
    tableName = "notification_sources",
    indices = [
        Index(value = ["sourceType", "identifier"], unique = true)
    ]
)
data class NotificationSourceEntity(
    @PrimaryKey
    val id: String,
    val sourceType: SourceType,
    val identifier: String,
    val displayName: String,
    val isTrusted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
