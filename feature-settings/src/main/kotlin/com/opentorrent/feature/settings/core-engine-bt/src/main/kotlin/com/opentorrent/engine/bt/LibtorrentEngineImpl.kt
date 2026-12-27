package com.opentorrent.engine.bt
import com.opentorrent.model.EngineSpeedSnapshot
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import org.libtorrent4j.*
import org.libtorrent4j.alerts.*
import org.libtorrent4j.swig.settings_pack
import java.io.File
import java.util.concurrent.ConcurrentHashMap

class LibtorrentEngineImpl : BtDownloadEngine {
    private val session = SessionManager()
    private val handles = ConcurrentHashMap<String, TorrentHandle>()
    private val hashMap = ConcurrentHashMap<String, String>()
    private val _statsFlow = MutableSharedFlow<EngineSpeedSnapshot>(extraBufferCapacity = 64)
    override val statsFlow = _statsFlow.asSharedFlow()

    override fun startSession() {
        val pack = SettingsPack().apply {
            setBoolean(settings_pack.bool_types.enable_dht.swigValue(), true)
            setBoolean(settings_pack.bool_types.enable_lsd.swigValue(), true)
            setBoolean(settings_pack.bool_types.enable_outgoing_utp.swigValue(), true)
            setBoolean(settings_pack.bool_types.enable_incoming_utp.swigValue(), true)
            setBoolean(settings_pack.bool_types.announce_to_all_trackers.swigValue(), true)
            setInteger(settings_pack.int_types.alert_mask.swigValue(), AlertType.STATUS.swig() or AlertType.STATE_UPDATE.swig())
        }
        session.addListener(object : AlertListener {
            override fun types() = intArrayOf(AlertType.STATE_UPDATE.swig())
            override fun alert(alert: Alert<*>) {
                if (alert is StateUpdateAlert) {
                    alert.status().forEach { s ->
                        val id = hashMap[s.infoHash().toHex()] ?: return@forEach
                        _statsFlow.tryEmit(EngineSpeedSnapshot(id, s.downloadPayloadRate().toLong(), s.uploadPayloadRate().toLong(), s.totalWantedDone(), s.allTimeUpload(), s.totalWanted(), s.numPeers(), s.numPeers(), s.numSeeds(), -1L))
                    }
                }
            }
        })
        if (!session.isRunning) session.start(SessionParams(pack))
    }

    override fun stopSession() { if (session.isRunning) session.stop(); handles.clear(); hashMap.clear() }
    override fun addMagnet(taskId: String, magnetUri: String, saveDir: String, sequential: Boolean) {
        val dir = File(saveDir).apply { mkdirs() }
        val params = AddTorrentParams.parseMagnetUri(magnetUri).apply { savePath(dir.absolutePath) }
        val h = TorrentHandle(session.swig().add_torrent(params.swig()))
        handles[taskId] = h; hashMap[h.infoHash().toHex()] = taskId
        if (sequential) h.setFlags(TorrentFlags.SEQUENTIAL_DOWNLOAD)
    }
    override fun pauseTask(taskId: String) { handles[taskId]?.pause() }
    override fun resumeTask(taskId: String) { handles[taskId]?.resume() }
    override fun stopSeeding(taskId: String) { handles[taskId]?.apply { unsetFlags(TorrentFlags.AUTO_MANAGED); pause() } }
    override fun removeTask(taskId: String, deleteFiles: Boolean) {
        val h = handles.remove(taskId) ?: return
        hashMap.remove(h.infoHash().toHex())
        if (deleteFiles) session.remove(h, SessionHandle.DELETE_FILES) else session.remove(h)
    }
    override fun setDownloadLimit(globalKBps: Int) { session.downloadRateLimit(globalKBps * 1024) }
    override fun setUploadLimit(globalKBps: Int) { session.uploadRateLimit(globalKBps * 1024) }
    override fun setTaskUploadLimit(taskId: String, kbps: Int) { handles[taskId]?.setUploadLimit(kbps * 1024) }
}