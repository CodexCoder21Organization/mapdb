package org.mapdb.issues

import org.junit.Assert.assertEquals
import org.junit.Test
import org.mapdb.*
import org.mapdb.volume.RandomAccessFileVol
import java.io.Closeable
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


    fun compactShouldBeThreadSafe(tx:Boolean, withCompactThread:Boolean) {
        val entries = 1000
        val initValue = 1000
        val updateCount = 100

        val db1 = TT.tempFile()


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
                    fileDeleteAfterClose = false,
                    concShift = DataIO.shift(DataIO.nextPowTwo(8)),
                    checksum = false,
                    isThreadSafe = true ,
                    checksumHeaderBypass = false)
        try {
            val recids = LongArray(entries)
            backgroundCompaction(withCompactThread) { store.compact() }.use {
                //init entries
                for (i in 0 until entries) {
                    recids[i] = store.put(initValue, Serializer.INTEGER)
                }
                assertEquals(recids.toSet().size, recids.size)


                //update 5 times each entry
                //increment each numbers based on previous saved value
                for (k in 0 until updateCount) {
                    for (recid in recids) {
                        //get -> increment -> store
                        store.update(recid, store.get(recid, Serializer.INTEGER)!!+1, Serializer.INTEGER)
                    }
                }
            }

            // verify
            for (recid in recids) {
                assertEquals(initValue + updateCount, store.get(recid, Serializer.INTEGER)!!)
            }
        } finally {
            store.close()
            if (db1.exists()) {
                db1.delete()
            }
        }
    }

    fun compactShouldBeThreadSafeWhenUsedByDB(tx:Boolean, withCompactThread:Boolean) {
        val db1 = TT.tempFile()

        val entries = 1000
        val initValue = 1000
        val expectedFinalValue = initValue + 5

        val make = if(!tx) DBMaker.fileDB(db1).closeOnJvmShutdown().make()
                    else DBMaker.fileDB(db1).closeOnJvmShutdown().transactionEnable().make()
        try {
            val open = make.hashMap("aaaaa", Serializer.INTEGER, Serializer.INTEGER).createOrOpen()
            backgroundCompaction(withCompactThread) { make.getStore().compact() }.use {
                //init entries
                for (i in 0..entries) {
                    open.put(i, initValue)
                }

                //update 5 times each entry
                //increment each numbers based on previous saved value
                for (k in 0..4) {
                    for (i in 0..entries) {
                        //get -> increment -> store
                        open.put(i, (open[i] ?: 0) + 1)
                    }
                }
            }

            // verify
            for (i in 0..entries) {
                assertEquals(expectedFinalValue, open[i] ?: 0)
            }
        } finally {
            make.close()
            if (db1.exists()) {
                db1.delete()
            }
        }
    }
}

internal fun backgroundCompaction(
        enabled: Boolean,
        stop: CountDownLatch = CountDownLatch(1),
        compact: () -> Unit
): Closeable {
    if (!enabled) return Closeable {}
    val worker = Thread {
        while (stop.count != 0L) {
            compact()
            Thread.sleep(10)
        }
    }
    worker.isDaemon = true
    worker.start()
    return Closeable { stop.countDown() }
}
