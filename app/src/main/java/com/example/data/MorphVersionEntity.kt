package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "morph_versions")
data class MorphVersionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: String,
    val versionNumber: Int,
    val targetImagePath: String,
    val faceImagePath: String,
    val resultImagePath: String,
    val blendingNotes: String,
    val modelUsed: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)
