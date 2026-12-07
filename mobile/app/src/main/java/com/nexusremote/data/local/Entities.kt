package com.nexusremote.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "paired_computers")
data class PairedComputerEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val hostname: String,
    val osVersion: String,
    val host: String,
    val port: Int,
    val tlsFingerprintSha256: String,
    val permissionsCsv: String,
    val connectionType: String,
    val lastConnectedAt: Long?,
    val createdAt: Long,
)

@Entity(tableName = "activity_logs")
data class ActivityLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val computerId: String,
    val computerName: String,
    val category: String,
    val action: String,
    val status: String,
    val connectionType: String,
    val details: String,
    val timestampMs: Long,
)
