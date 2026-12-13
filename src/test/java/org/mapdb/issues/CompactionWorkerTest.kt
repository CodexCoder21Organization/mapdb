package org.mapdb.issues

import org.junit.Assert.*
import org.junit.Test
import org.mapdb.DBMaker
import org.mapdb.Store
import org.mapdb.StoreDirect
import org.mapdb.TT
import org.mapdb.volume.RandomAccessFileVol
import java.io.Closeable
import java.nio.file.Files
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.LockSupport

class CompactionWorkerTest {
    @Test fun stressAdmittedCompactionBeforeStoreClose() {
        val file = TT.tempFile()
        Closeable { Files.deleteIfExists(file.toPath()) }.use {
            val store = StoreDirect.make(file.absolutePath, RandomAccessFileVol.FACTORY)
            checkShutdown(store, Closeable { store.close() })
        }
    }

    @Test fun stressAdmittedCompactionBeforeDatabaseClose() {
        val file = TT.tempFile()
        Closeable { Files.deleteIfExists(file.toPath()) }.use {
            val db = DBMaker.fileDB(file).make()
            checkShutdown(db.getStore(), db)
        }
    }

    private fun checkShutdown(store: Store, resource: Closeable) {
        val owner = Thread.currentThread()
        val admitted = CountDownLatch(1)
        val leaving = CountDownLatch(1)
        lateinit var worker: Thread
        var failure: Throwable? = null
        resource.use {
            backgroundCompaction(true) {
                worker = Thread.currentThread()
                admitted.countDown()
                check(leaving.await(10, TimeUnit.SECONDS))
                // Let the owner reach its wait for us or prematurely close the file.
                while (!store.isClosed && owner.state != Thread.State.WAITING) {
                    LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(1))
                }
                try {
                    store.compact()
                } catch (t: Throwable) {
                    failure = t
                    throw t
                }
            }.use {
                try {
                    assertTrue(admitted.await(10, TimeUnit.SECONDS))
                } finally {
                    leaving.countDown()
                }
            }
        }
        val activeAtClose = worker.isAlive
        worker.join(10_000)
        failure?.let { throw AssertionError("Store closed before admitted compaction completed", it) }
        assertFalse("Compaction worker outlived the file", activeAtClose)
    }

    @Test fun stressWorkerFailureReachesOwner() {
        val error = AssertionError("worker failed")
        val started = CountDownLatch(1)
        val observed = runCatching {
            backgroundCompaction(true) {
                started.countDown()
                throw error
            }.use { assertTrue(started.await(10, TimeUnit.SECONDS)) }
        }.exceptionOrNull()
        assertSame(error, observed)
    }

    @Test fun stressOwnerAndWorkerFailuresAreBothReported() {
        val ownerFailure = AssertionError("owner failed")
        val workerFailure = AssertionError("worker failed")
        val started = CountDownLatch(1)
        val observed = runCatching {
            backgroundCompaction(true) {
                started.countDown()
                throw workerFailure
            }.use {
                assertTrue(started.await(10, TimeUnit.SECONDS))
                throw ownerFailure
            }
        }.exceptionOrNull()
        assertSame(ownerFailure, observed)
        assertArrayEquals(arrayOf(workerFailure), ownerFailure.suppressed)
    }
}
