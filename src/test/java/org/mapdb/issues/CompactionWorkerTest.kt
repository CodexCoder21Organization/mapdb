package org.mapdb.issues

import org.junit.Assert.*
import org.junit.Test
import org.mapdb.DBMaker
import org.mapdb.Store
import org.mapdb.Serializer
import org.mapdb.StoreDirect
import org.mapdb.TT
import org.mapdb.volume.RandomAccessFileVol
import java.io.Closeable
import java.nio.file.Files
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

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

    @Test fun stressInterruptedOwnerStillWaitsForCompaction() {
        val file = TT.tempFile()
        Closeable { Files.deleteIfExists(file.toPath()) }.use {
            val store = StoreDirect.make(file.absolutePath, RandomAccessFileVol.FACTORY)
            checkShutdown(store, Closeable { store.close() }, interruptOwner = true)
        }
    }

    private fun checkShutdown(store: Store, resource: Closeable, interruptOwner: Boolean = false) {
        val admitted = CountDownLatch(1)
        val stop = CountDownLatch(1)
        val completed = AssertionError("Admitted compaction completed")
        var worker: Thread? = null
        var failure: Throwable? = null
        var interruptPreserved = false
        var activeAtClose = false
        val observed = resource.use {
            try {
                backgroundCompaction(true, stop) {
                    worker = Thread.currentThread()
                    admitted.countDown()
                    // The owner must stop the loop before this admitted call can finish.
                    check(stop.await(10, TimeUnit.SECONDS))
                    try {
                        store.compact()
                    } catch (t: Throwable) {
                        failure = t
                        throw t
                    }
                    throw completed
                }.use {
                    assertTrue(admitted.await(10, TimeUnit.SECONDS))
                    if (interruptOwner) Thread.currentThread().interrupt()
                }
                null
            } catch (t: Throwable) {
                if (t !== completed) throw t
                t
            } finally {
                if (interruptOwner) interruptPreserved = Thread.interrupted()
                activeAtClose = worker?.isAlive == true
            }
        }
        worker?.join(10_000)
        failure?.let { throw AssertionError("Admitted compaction failed", it) }
        assertFalse("Compaction worker outlived the file", activeAtClose)
        assertSame(completed, observed)
        if (interruptOwner) assertTrue("Owner interrupt was lost", interruptPreserved)
    }

    @Test fun transactionFilesAreRemovedEvenWhenTheOwnerFails() {
        val ownerFailure = AssertionError("owner failed after writing")
        val observed = runCatching {
            withCompactionDatabase(true) { db ->
                db.hashMap("data", Serializer.INTEGER, Serializer.INTEGER).createOrOpen().put(1, 2)
                throw ownerFailure
            }
        }.exceptionOrNull()
        assertSame(ownerFailure, observed)
        assertArrayEquals(emptyArray<Throwable>(), ownerFailure.suppressed)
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
