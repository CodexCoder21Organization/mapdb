package org.mapdb.issues

import com.google.common.util.concurrent.Uninterruptibles
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mapdb.*
import org.mapdb.volume.RandomAccessFileVol
import java.io.Closeable
import java.io.File
import java.nio.file.Files
import java.util.concurrent.CountDownLatch

class Issues760_compact_thread_safe {

    @Test fun compactShouldBeThreadSafe1() = compactShouldBeThreadSafe(false,false)
    @Test fun compactShouldBeThreadSafeWhenUsedByDB1() = compactShouldBeThreadSafeWhenUsedByDB(false,false)

    @Test fun compactShouldBeThreadSafe2() = compactShouldBeThreadSafe(false,true)
    @Test fun compactShouldBeThreadSafeWhenUsedByDB2() = compactShouldBeThreadSafeWhenUsedByDB(false,true)

    @Test fun compactShouldBeThreadSafe3() = compactShouldBeThreadSafe(true,false)
    @Test fun compactShouldBeThreadSafeWhenUsedByDB3() = compactShouldBeThreadSafeWhenUsedByDB(true,false)

    @Test fun compactShouldBeThreadSafe4() = compactShouldBeThreadSafe(true,true)
    @Test fun compactShouldBeThreadSafeWhenUsedByDB4() = compactShouldBeThreadSafeWhenUsedByDB(true,true)

    fun compactShouldBeThreadSafe(tx:Boolean, withCompactThread:Boolean) = withCompactionFile { db1 ->
        val entries = 1000
        val initValue = 1000
        val updateCount = 100

        val store =  if(!tx) StoreDirect.make(file = db1.absolutePath, volumeFactory = RandomAccessFileVol.FACTORY,
                fileLockWait = 0,
                allocateIncrement = 0,
                allocateStartSize = 0,
                isReadOnly = false,
                fileDeleteAfterClose = false,
                fileDeleteAfterOpen = false,
                concShift = DataIO.shift(DataIO.nextPowTwo(8)),
                checksum = false,
                isThreadSafe = true ,
                checksumHeaderBypass = false)
            else
                StoreWAL.make(file = db1.absolutePath, volumeFactory = RandomAccessFileVol.FACTORY,
                    fileLockWait = 0,
                    allocateIncrement = 0,
                    allocateStartSize = 0,
                    fileDeleteAfterClose = true,
                    concShift = DataIO.shift(DataIO.nextPowTwo(8)),
                    checksum = false,
                    isThreadSafe = true ,
                    checksumHeaderBypass = false)
        Closeable { store.close() }.use {
            val recids = LongArray(entries)
            backgroundCompaction(withCompactThread) { store.compact() }.use {
                for (i in 0 until entries) {
                    recids[i] = store.put(initValue, Serializer.INTEGER)
                }
                assertEquals(recids.toSet().size, recids.size)

                for (k in 0 until updateCount) {
                    for (recid in recids) {
                        store.update(recid, store.get(recid, Serializer.INTEGER)!!+1, Serializer.INTEGER)
                    }
                }
            }

            for (recid in recids) {
                assertEquals(initValue + updateCount, store.get(recid, Serializer.INTEGER)!!)
            }
        }
    }

    fun compactShouldBeThreadSafeWhenUsedByDB(tx:Boolean, withCompactThread:Boolean) = withCompactionDatabase(tx) { db ->
        val entries = 1000
        val initValue = 1000
        val expectedFinalValue = initValue + 5

        val open = db.hashMap("aaaaa", Serializer.INTEGER, Serializer.INTEGER).createOrOpen()
        backgroundCompaction(withCompactThread) { db.getStore().compact() }.use {
            for (i in 0..entries) {
                open.put(i, initValue)
            }

            for (k in 0..4) {
                for (i in 0..entries) {
                    open.put(i, (open[i] ?: 0) + 1)
                }
            }
        }

        for (i in 0..entries) {
            assertEquals(expectedFinalValue, open[i] ?: 0)
        }
    }
}

internal fun withCompactionDatabase(tx: Boolean, block: (DB) -> Unit) = withCompactionFile { file ->
    val maker = DBMaker.fileDB(file).closeOnJvmShutdown()
    if (tx) maker.transactionEnable().fileDeleteAfterClose()
    maker.make().use(block)
}

private fun withCompactionFile(block: (File) -> Unit) {
    val directory = TT.tempDir()
    val file = File(directory, "store")
    Closeable {
        Files.deleteIfExists(file.toPath())
        val remaining = Files.newDirectoryStream(directory.toPath()).use { it.toList() }
        Closeable {
            remaining.forEach { Files.deleteIfExists(it) }
            Files.delete(directory.toPath())
        }.use {
            assertEquals("Files left after closing the store", emptyList<String>(), remaining.map { it.fileName.toString() })
        }
    }.use { block(file) }
}

internal fun backgroundCompaction(
        enabled: Boolean,
        stop: CountDownLatch = CountDownLatch(1),
        compact: () -> Unit
): Closeable {
    if (!enabled) return Closeable {}
    var failure: Throwable? = null
    val worker = Thread {
        // Run at least once even if the updates finish before the worker starts.
        do {
            compact()
            Thread.sleep(10)
        } while (stop.count != 0L)
    }
    worker.isDaemon = true
    worker.uncaughtExceptionHandler = Thread.UncaughtExceptionHandler { _, cause -> failure = cause }
    worker.start()
    return Closeable {
        stop.countDown()
        Uninterruptibles.joinUninterruptibly(worker)
        failure?.let { throw it }
    }
}
