package com.opentorrent.storage
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadTaskDao {
    @Query("SELECT * FROM download_tasks ORDER BY priority DESC, createdAt DESC") fun observeAll(): Flow<List<DownloadTaskEntity>>
    @Query("SELECT * FROM download_tasks WHERE status = 'SEEDING' ORDER BY createdAt DESC") fun observeSeeding(): Flow<List<DownloadTaskEntity>>
    @Query("SELECT * FROM download_tasks WHERE id = :id") suspend fun getById(id: String): DownloadTaskEntity?
    @Query("SELECT * FROM download_tasks WHERE status = :status") suspend fun getByStatus(status: String): List<DownloadTaskEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(entity: DownloadTaskEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertAll(entities: List<DownloadTaskEntity>)
    @Query("DELETE FROM download_tasks WHERE id = :id") suspend fun deleteById(id: String)
    @Query("UPDATE download_tasks SET seedEnabled = :enabled, updatedAt = :now WHERE id IN (:ids)") suspend fun setSeedEnabledBatch(ids: List<String>, enabled: Boolean, now: Long)
}

@Dao
interface SegmentCheckpointDao {
    @Query("SELECT * FROM http_segment_checkpoints WHERE taskId = :taskId ORDER BY segmentIndex ASC") suspend fun getSegments(taskId: String): List<SegmentCheckpointEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(segment: SegmentCheckpointEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertAll(segments: List<SegmentCheckpointEntity>)
    @Query("DELETE FROM http_segment_checkpoints WHERE taskId = :taskId") suspend fun deleteByTask(taskId: String)
}