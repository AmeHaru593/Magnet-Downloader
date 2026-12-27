package com.opentorrent.storage
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.opentorrent.model.*

@Entity(tableName = "download_tasks")
data class DownloadTaskEntity(
    @PrimaryKey val id: String, val type: String, val name: String, val sourceUri: String, val saveDir: String,
    val totalBytes: Long, val downloadedBytes: Long, val uploadedBytes: Long, val downloadSpeed: Long, val uploadSpeed: Long,
    val status: String, val progress: Float, val etaSeconds: Long, val peers: Int, val seeds: Int,
    val segmentCount: Int, val downloadLimitKBps: Int, val priority: Int, val sequentialStreaming: Boolean,
    val etag: String?, val lastModified: String?, val seedEnabled: Boolean, val seedRatioLimit: Double,
    val seedTimeLimitMinutes: Int, val uploadLimitKBps: Int, val seedStartedAt: Long?, val seedStoppedReason: String,
    val createdAt: Long, val updatedAt: Long, val errorMessage: String?
)

@Entity(tableName = "http_segment_checkpoints", primaryKeys = ["taskId", "segmentIndex"])
data class SegmentCheckpointEntity(val taskId: String, val segmentIndex: Int, val startByte: Long, val endByte: Long, val downloadedBytes: Long)

fun DownloadTaskEntity.toModel() = DownloadTask(id, TaskType.valueOf(type), name, sourceUri, saveDir, totalBytes, downloadedBytes, uploadedBytes, downloadSpeed, uploadSpeed, TaskStatus.valueOf(status), progress, etaSeconds, peers, seeds, segmentCount, downloadLimitKBps, priority, sequentialStreaming, etag, lastModified, SeedingConfig(seedEnabled, seedRatioLimit, seedTimeLimitMinutes, uploadLimitKBps, seedStartedAt, SeedStoppedReason.valueOf(seedStoppedReason)), createdAt, updatedAt, errorMessage)
fun DownloadTask.toEntity() = DownloadTaskEntity(id, type.name, name, sourceUri, saveDir, totalBytes, downloadedBytes, uploadedBytes, downloadSpeed, uploadSpeed, status.name, progress, etaSeconds, peers, seeds, segmentCount, downloadLimitKBps, priority, sequentialStreaming, etag, lastModified, seeding.seedEnabled, seeding.seedRatioLimit, seeding.seedTimeLimitMinutes, seeding.uploadLimitKBps, seeding.seedStartedAt, seeding.seedStoppedReason.name, createdAt, updatedAt, errorMessage)
fun SegmentCheckpointEntity.toModel() = HttpSegmentCheckpoint(taskId, segmentIndex, startByte, endByte, downloadedBytes)
fun HttpSegmentCheckpoint.toEntity() = SegmentCheckpointEntity(taskId, segmentIndex, startByte, endByte, downloadedBytes)