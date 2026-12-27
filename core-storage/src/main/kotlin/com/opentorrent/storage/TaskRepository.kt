package com.opentorrent.storage
import com.opentorrent.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface TaskRepository {
    fun observeTasks(): Flow<List<DownloadTask>>
    fun observeSeedingTasks(): Flow<List<DownloadTask>>
    suspend fun getTask(id: String): DownloadTask?
    suspend fun getByStatus(status: TaskStatus): List<DownloadTask>
    suspend fun save(task: DownloadTask)
    suspend fun saveAll(tasks: List<DownloadTask>)
    suspend fun delete(id: String)
    suspend fun setSeedEnabledBatch(ids: List<String>, enabled: Boolean)
    suspend fun getSegments(taskId: String): List<HttpSegmentCheckpoint>
    suspend fun saveSegments(segments: List<HttpSegmentCheckpoint>)
    suspend fun saveSegment(segment: HttpSegmentCheckpoint)
    suspend fun clearSegments(taskId: String)
}

class RoomTaskRepository(private val taskDao: DownloadTaskDao, private val segmentDao: SegmentCheckpointDao) : TaskRepository {
    override fun observeTasks() = taskDao.observeAll().map { it.map(DownloadTaskEntity::toModel) }
    override fun observeSeedingTasks() = taskDao.observeSeeding().map { it.map(DownloadTaskEntity::toModel) }
    override suspend fun getTask(id: String) = taskDao.getById(id)?.toModel()
    override suspend fun getByStatus(status: TaskStatus) = taskDao.getByStatus(status.name).map(DownloadTaskEntity::toModel)
    override suspend fun save(task: DownloadTask) = taskDao.upsert(task.toEntity())
    override suspend fun saveAll(tasks: List<DownloadTask>) = taskDao.upsertAll(tasks.map(DownloadTask::toEntity))
    override suspend fun delete(id: String) { segmentDao.deleteByTask(id); taskDao.deleteById(id) }
    override suspend fun setSeedEnabledBatch(ids: List<String>, enabled: Boolean) = taskDao.setSeedEnabledBatch(ids, enabled, System.currentTimeMillis())
    override suspend fun getSegments(taskId: String) = segmentDao.getSegments(taskId).map(SegmentCheckpointEntity::toModel)
    override suspend fun saveSegments(segments: List<HttpSegmentCheckpoint>) = segmentDao.upsertAll(segments.map(HttpSegmentCheckpoint::toEntity))
    override suspend fun saveSegment(segment: HttpSegmentCheckpoint) = segmentDao.upsert(segment.toEntity())
    override suspend fun clearSegments(taskId: String) = segmentDao.deleteByTask(taskId)
}