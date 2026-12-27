package com.opentorrent.engine.bt
import com.opentorrent.model.*
import kotlinx.coroutines.flow.Flow

interface BtDownloadEngine {
    val statsFlow: Flow<EngineSpeedSnapshot>
    fun startSession()
    fun stopSession()
    fun addMagnet(taskId: String, magnetUri: String, saveDir: String, sequential: Boolean)
    fun pauseTask(taskId: String)
    fun resumeTask(taskId: String)
    fun stopSeeding(taskId: String)
    fun removeTask(taskId: String, deleteFiles: Boolean)
    fun setDownloadLimit(globalKBps: Int)
    fun setUploadLimit(globalKBps: Int)
    fun setTaskUploadLimit(taskId: String, kbps: Int)
}