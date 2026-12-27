package com.opentorrent.engine.http
import com.opentorrent.model.*
import com.opentorrent.storage.TaskRepository
import kotlinx.coroutines.*
import okhttp3.*
import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

class HttpDownloadEngine(private val repository: TaskRepository, val globalRateLimiter: TokenBucketRateLimiter = TokenBucketRateLimiter(0L)) {
    private val client = OkHttpClient.Builder()
        .connectionPool(ConnectionPool(32, 5, TimeUnit.MINUTES))
        .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
        .followRedirects(true).followSslRedirects(true)
        .connectTimeout(20, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS).build()
    private val running = ConcurrentHashMap<String, Job>()
    private val pauses = ConcurrentHashMap<String, AtomicBoolean>()

    fun start(scope: CoroutineScope, task: DownloadTask, onProgress: (EngineSpeedSnapshot) -> Unit, onComplete: () -> Unit, onError: (String) -> Unit) {
        if (running.containsKey(task.id)) return
        val paused = AtomicBoolean(false); pauses[task.id] = paused
        running[task.id] = scope.launch(Dispatchers.IO) {
            try {
                val out = File(task.saveDir, task.name).apply { parentFile?.mkdirs() }
                val existing = out.length()
                val req = Request.Builder().url(task.sourceUri).apply { if (existing > 0) header("Range", "bytes=$existing-") }.build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful && resp.code != 206) error("HTTP ${resp.code}")
                    val body = resp.body ?: error("Empty body")
                    val total = if (resp.code == 206) existing + body.contentLength() else body.contentLength()
                    RandomAccessFile(out, "rw").use { raf ->
                        if (resp.code == 206) raf.seek(existing) else raf.setLength(0L)
                        val buf = ByteArray(64 * 1024); var done = if (resp.code == 206) existing else 0L
                        body.byteStream().use { ins ->
                            while (isActive && !paused.get()) {
                                val r = ins.read(buf); if (r == -1) break
                                globalRateLimiter.acquire(r); raf.write(buf, 0, r); done += r
                                onProgress(EngineSpeedSnapshot(task.id, 0L, 0L, done, 0L, total, 1))
                            }
                        }
                    }
                }
                if (!paused.get() && isActive) onComplete()
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { if (!paused.get()) onError(e.message ?: "HTTP failed") }
            finally { running.remove(task.id); pauses.remove(task.id) }
        }
    }
    fun pause(taskId: String) { pauses[taskId]?.set(true); running[taskId]?.cancel() }
}