package com.opentorrent.model

enum class TaskType { HTTP, BT, MAGNET }

enum class TaskStatus { QUEUED, DOWNLOADING, PAUSED, SEEDING, COMPLETED, ERROR, STOPPED }

enum class SeedStoppedReason { NONE, MANUAL, RATIO, TIME, GLOBAL_OFF }

data class SeedingConfig(
    val seedEnabled: Boolean = false,
    val seedRatioLimit: Double = 1.0,
    val seedTimeLimitMinutes: Int = 60,
    val uploadLimitKBps: Int = 0,
    val seedStartedAt: Long? = null,
    val seedStoppedReason: SeedStoppedReason = SeedStoppedReason.NONE
)

data class DownloadTask(
    val id: String,
    val type: TaskType,
    val name: String,
    val sourceUri: String,
    val saveDir: String,
    val totalBytes: Long = 0L,
    val downloadedBytes: Long = 0L,
    val uploadedBytes: Long = 0L,
    val downloadSpeed: Long = 0L,
    val uploadSpeed: Long = 0L,
    val status: TaskStatus = TaskStatus.QUEUED,
    val progress: Float = 0f,
    val etaSeconds: Long = -1L,
    val peers: Int = 0,
    val seeds: Int = 0,
    val segmentCount: Int = 8,
    val downloadLimitKBps: Int = 0,
    val priority: Int = 0,
    val sequentialStreaming: Boolean = false,
    val etag: String? = null,
    val lastModified: String? = null,
    val seeding: SeedingConfig = SeedingConfig(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val errorMessage: String? = null
) {
    val currentRatio: Double
        get() = if (totalBytes > 0L) uploadedBytes.toDouble() / totalBytes.toDouble() else 0.0
}

data class HttpSegmentCheckpoint(
    val taskId: String,
    val segmentIndex: Int,
    val startByte: Long,
    val endByte: Long,
    val downloadedBytes: Long
) {
    val currentOffset: Long get() = startByte + downloadedBytes
    val remainingBytes: Long get() = (endByte - currentOffset + 1L).coerceAtLeast(0L)
    val isComplete: Boolean get() = endByte >= startByte && currentOffset > endByte
}

data class TorrentFileEntry(
    val index: Int,
    val path: String,
    val sizeBytes: Long,
    val downloadedBytes: Long,
    val selected: Boolean
)

data class EngineSpeedSnapshot(
    val taskId: String,
    val downloadSpeedBps: Long,
    val uploadSpeedBps: Long,
    val downloadedBytes: Long,
    val uploadedBytes: Long,
    val totalBytes: Long,
    val activeConnections: Int,
    val peers: Int = 0,
    val seeds: Int = 0,
    val etaSeconds: Long = -1L
)