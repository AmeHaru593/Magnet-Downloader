package com.opentorrent.service
import com.opentorrent.engine.bt.BtDownloadEngine
import com.opentorrent.model.*
import com.opentorrent.storage.SettingsDataStore
import com.opentorrent.storage.TaskRepository
import kotlinx.coroutines.flow.first

class SeedingManager(
    private val repository: TaskRepository,
    private val settingsStore: SettingsDataStore,
    private val btEngine: BtDownloadEngine,
    private val stateMachine: TaskStateMachine = TaskStateMachine()
) {
    suspend fun setGlobalSeeding(enabled: Boolean) {
        settingsStore.updateSeeding { it.copy(seedGlobalEnabled = enabled) }
        if (!enabled) stopAllSeeding(SeedStoppedReason.GLOBAL_OFF)
    }
    suspend fun stopAllSeeding(reason: SeedStoppedReason = SeedStoppedReason.MANUAL) {
        val list = repository.getByStatus(TaskStatus.SEEDING).map { btEngine.stopSeeding(it.id); stateMachine.stopSeeding(it, reason) }
        if (list.isNotEmpty()) repository.saveAll(list)
    }
    suspend fun toggleTaskSeeding(taskId: String, enabled: Boolean) {
        val t = repository.getTask(taskId) ?: return
        val g = settingsStore.settings.first().seeding.seedGlobalEnabled
        val next = when {
            enabled && (t.status == TaskStatus.COMPLETED || t.status == TaskStatus.STOPPED) && g && t.type != TaskType.HTTP -> { btEngine.resumeTask(taskId); stateMachine.startSeedingManually(t, true) }
            !enabled && t.status == TaskStatus.SEEDING -> { btEngine.stopSeeding(taskId); stateMachine.stopSeeding(t, SeedStoppedReason.MANUAL) }
            else -> t.copy(seeding = t.seeding.copy(seedEnabled = enabled))
        }
        repository.save(next)
    }
    suspend fun setBatchSeeding(ids: List<String>, enabled: Boolean) {
        repository.setSeedEnabledBatch(ids, enabled)
        if (!enabled) ids.forEach { id -> repository.getTask(id)?.let { if (it.status == TaskStatus.SEEDING) { btEngine.stopSeeding(id); repository.save(stateMachine.stopSeeding(it, SeedStoppedReason.MANUAL)) } } }
    }
}