package com.opentorrent.engine.http
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class TokenBucketRateLimiter(@Volatile var bytesPerSecond: Long = 0L) {
    private val mutex = Mutex()
    private var tokens = 0.0
    private var lastNanos = System.nanoTime()
    suspend fun acquire(bytes: Int) {
        val rate = bytesPerSecond
        if (rate <= 0L || bytes <= 0) return
        while (true) {
            val sleepMs = mutex.withLock {
                val now = System.nanoTime()
                tokens = (tokens + ((now - lastNanos).coerceAtLeast(0L) / 1e9) * rate).coerceAtMost(rate.toDouble())
                lastNanos = now
                if (tokens >= bytes) { tokens -= bytes; 0L } else (((bytes - tokens) / rate) * 1000.0).toLong().coerceAtLeast(5L)
            }
            if (sleepMs == 0L) return
            delay(sleepMs)
        }
    }
}