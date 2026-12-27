package com.opentorrent.model

class TaskStateMachine {
    fun onDownloadCompleted(task: DownloadTask, globalSeedEnabled: Boolean, nowMs: Long = System.currentTimeMillis()): DownloadTask {
        val canSeed = globalSeedEnabled && task.seeding.seedEnabled && task.type != TaskType.HTTP
        return if (canSeed) {
            task.copy(
                status = TaskStatus.SEEDING, progress = 1f, downloadSpeed = 0L, etaSeconds = 0L, updatedAt = nowMs,
                seeding = task.seeding.copy(seedStartedAt = nowMs, seedStoppedReason = SeedStoppedReason.NONE)
            )
        } else {
            task.copy(
                status = TaskStatus.COMPLETED, progress = 1f, downloadSpeed = 0L, uploadSpeed = 0L, etaSeconds = 0L, updatedAt = nowMs,
                seeding = task.seeding.copy(
                    seedStartedAt = null,
                    seedStoppedReason = if (!globalSeedEnabled && task.seeding.seedEnabled) SeedStoppedReason.GLOBAL_OFF else SeedStoppedReason.NONE
                )
            )
        }
    }

    fun evaluateSeedingLimit(task: DownloadTask, globalSeedEnabled: Boolean, nowMs: Long = System.currentTimeMillis()): SeedStoppedReason {
        if (task.status != TaskStatus.SEEDING) return SeedStoppedReason.NONE
        if (!globalSeedEnabled) return SeedStoppedReason.GLOBAL_OFF
        if (!task.seeding.seedEnabled) return SeedStoppedReason.MANUAL
        if (task.seeding.seedRatioLimit > 0.0 && task.currentRatio >= task.seeding.seedRatioLimit) return SeedStoppedReason.RATIO
        val started = task.seeding.seedStartedAt
        if (task.seeding.seedTimeLimitMinutes > 0 && started != null && (nowMs - started) >= task.seeding.seedTimeLimitMinutes * 60_000L) {
            return SeedStoppedReason.TIME
        }
        return SeedStoppedReason.NONE
    }

    fun stopSeeding(task: DownloadTask, reason: SeedStoppedReason, toStoppedState: Boolean = false, nowMs: Long = System.currentTimeMillis()): DownloadTask =
        task.copy(
            status = if (toStoppedState) TaskStatus.STOPPED else TaskStatus.COMPLETED,
            uploadSpeed = 0L, updatedAt = nowMs,
            seeding = task.seeding.copy(
                seedStartedAt = null,
                seedStoppedReason = reason,
                seedEnabled = if (reason == SeedStoppedReason.MANUAL) false else task.seeding.seedEnabled
            )
        )

    fun startSeedingManually(task: DownloadTask, globalSeedEnabled: Boolean, nowMs: Long = System.currentTimeMillis()): DownloadTask {
        if (!globalSeedEnabled || task.type == TaskType.HTTP) return task
        if (task.status != TaskStatus.COMPLETED && task.status != TaskStatus.STOPPED) return task
        return task.copy(
            status = TaskStatus.SEEDING, updatedAt = nowMs,
            seeding = task.seeding.copy(seedEnabled = true, seedStartedAt = nowMs, seedStoppedReason = SeedStoppedReason.NONE)
        )
    }

    fun pause(task: DownloadTask, nowMs: Long = System.currentTimeMillis()): DownloadTask =
        if (task.status == TaskStatus.DOWNLOADING || task.status == TaskStatus.QUEUED) {
            task.copy(status = TaskStatus.PAUSED, downloadSpeed = 0L, uploadSpeed = 0L, etaSeconds = -1L, updatedAt = nowMs)
        } else task

    fun resume(task: DownloadTask, nowMs: Long = System.currentTimeMillis()): DownloadTask =
        if (task.status == TaskStatus.PAUSED || task.status == TaskStatus.ERROR || task.status == TaskStatus.STOPPED) {
            task.copy(status = TaskStatus.QUEUED, errorMessage = null, updatedAt = nowMs)
        } else task
}