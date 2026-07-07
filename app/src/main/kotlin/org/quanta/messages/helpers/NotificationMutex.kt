package org.quanta.messages.helpers

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

object NotificationMutex {
    private val mutexes = mutableMapOf<Long, Mutex>()

    suspend fun <T> withThreadLock(threadId: Long, block: suspend () -> T): T {
        val mutex = synchronized(mutexes) {
            mutexes.getOrPut(threadId) { Mutex() }
        }
        return mutex.withLock { block() }
    }

    fun stableNotificationId(threadId: Long): Int {
        return (threadId xor (threadId ushr 32)).toInt() and 0x7FFFFFFF
    }
}
