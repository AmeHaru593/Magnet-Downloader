package com.opentorrent.engine.bt

import com.opentorrent.model.EngineSpeedSnapshot
import com.opentorrent.model.TorrentFileEntry
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import org.libtorrent4j.*
import org.libtorrent4j.alerts.*
import org.libtorrent4j.swig.error_code
import org.libtorrent4j.swig.settings_pack
import java.io.File
import java.util.concurrent.ConcurrentHashMap

class LibtorrentEngineImpl : BtDownloadEngine {
    private val session = SessionManager()
    private val handles = ConcurrentHashMap<String, TorrentHandle>()
    private val _statsFlow = MutableSharedFlow<EngineSpeedSnapshot>(extraBufferCapacity = 64)
    override val statsFlow = _statsFlow.asSharedFlow()

    override fun startSession() {
        val pack = SettingsPack().apply {
            setBoolean(settings_pack.bool_types.enable_dht.swigValue(), true)
            setBoolean(settings_pack.bool_types.enable_lsd.swigValue(), true)
            setBoolean(settings_pack.bool_types.enable_outgoing_utp.swigValue(), true)
            setBoolean(settings_pack.bool_types.enable_incoming_utp.swigValue(), true)
            setBoolean(settings_pack.bool_types.announce_to_all_trackers.swigValue(), true)
        }
        session.addListener(object : AlertListener {
            override fun types() = intArrayOf(AlertType.STATE_UPDATE.swig())
            override fun alert(alert: Alert<*>) {
                if (alert is StateUpdateAlert) {
                    handles.forEach { (id, handle) ->
                        runCatching {
                            val s = handle.status()
                            _statsFlow.tryEmit(
                                EngineSpeedSnapshot(
                                    taskId = id,
                                    downloadSpeedBps = s.downloadPayloadRate().toLong(),
                                    uploadSpeedBps = s.uploadPayloadRate().toLong(),
                                    downloadedBytes = s.totalWantedDone(),
                                    uploadedBytes = s.allTimeUpload(),
                                    totalBytes = s.totalWanted(),
                                    activeConnections = s.numPeers(),
                                    peers = s.numPeers(),
                                    seeds = s.numSeeds(),
                                    etaSeconds = -1L
                                )
                            )
                        }
                    }
                }
            }
        })
        if (!session.isRunning) session.start(SessionParams(pack))
    }

    override fun stopSession() {
        if (session.isRunning) session.stop()
        handles.clear()
    }

    override fun addMagnet(taskId: String, magnetUri: String, saveDir: String, sequential: Boolean) {
        if (!session.isRunning) startSession()
        handles[taskId]?.let { existing ->
            existing.resume()
            return
        }
        val dir = File(saveDir).apply { mkdirs() }
        val params = AddTorrentParams.parseMagnetUri(magnetUri)
        params.setSavePath(dir.absolutePath)
        val ec = error_code()
        val nativeHandle = session.swig().add_torrent(params.swig(), ec)
        if (!ec.failed()) {
            val h = TorrentHandle(nativeHandle)
            handles[taskId] = h
            if (sequential) h.setFlags(TorrentFlags.SEQUENTIAL_DOWNLOAD)
            h.resume()
        }
    }

    fun getTaskFiles(taskId: String): List<TorrentFileEntry> {
        val h = handles[taskId] ?: return emptyList()
        return runCatching {
            if (!h.status().hasMetadata()) return emptyList()
            val info = h.torrentFile() ?: return emptyList()
            val fs = info.files()
            val count = fs.numFiles()
            val priorities = h.filePriorities()
            val progress = h.fileProgress()
            (0 until count).map { i ->
                val prio = priorities.getOrNull(i) ?: Priority.DEFAULT
                TorrentFileEntry(
                    index = i,
                    path = fs.filePath(i),
                    sizeBytes = fs.fileSize(i),
                    downloadedBytes = progress.getOrNull(i) ?: 0L,
                    selected = prio != Priority.IGNORE
                )
            }
        }.getOrDefault(emptyList())
    }

    fun setFilePriorities(taskId: String, selectedIndices: Set<Int>) {
        val h = handles[taskId] ?: return
        runCatching {
            val info = h.torrentFile() ?: return
            val count = info.files().numFiles()
            val priorities = Array(count) { i ->
                if (i in selectedIndices) Priority.DEFAULT else Priority.IGNORE
            }
            h.prioritizeFiles(priorities)
        }
    }

    override fun pauseTask(taskId: String) {
        handles[taskId]?.pause()
    }

    override fun resumeTask(taskId: String) {
        handles[taskId]?.resume()
    }

    override fun stopSeeding(taskId: String) {
        handles[taskId]?.apply {
            unsetFlags(TorrentFlags.AUTO_MANAGED)
            pause()
        }
    }

    override fun removeTask(taskId: String, deleteFiles: Boolean) {
        val h = handles.remove(taskId) ?: return
        if (deleteFiles) session.remove(h, SessionHandle.DELETE_FILES) else session.remove(h)
    }

    override fun setDownloadLimit(globalKBps: Int) {
        session.downloadRateLimit(globalKBps * 1024)
    }

    override fun setUploadLimit(globalKBps: Int) {
        session.uploadRateLimit(globalKBps * 1024)
    }

    override fun setTaskUploadLimit(taskId: String, kbps: Int) {
        handles[taskId]?.setUploadLimit(kbps * 1024)
    }
}
