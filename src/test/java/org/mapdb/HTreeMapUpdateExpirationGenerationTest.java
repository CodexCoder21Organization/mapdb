package org.mapdb;

import org.junit.Test;

import java.util.Collections;
import java.util.HashMap;

import static org.junit.Assert.*;

public class HTreeMapUpdateExpirationGenerationTest {

    @Test(timeout = 10000)
    public void reinsertedGenerationNeedsItsOwnUpdate() throws InterruptedException {
        DB db = DBMaker.heapDB().make();
        try {
            HTreeMap<Integer, Integer> map = db.hashMap("map", Serializer.INTEGER, Serializer.INTEGER)
                    .expireAfterUpdate(300)
                    .create();
            assertNull(map.put(1, 10));
            assertEquals(Integer.valueOf(10), map.put(1, 11));
            Thread.sleep(301);
            map.expireEvict();
            assertNull(map.get(1));

            assertNull(map.put(1, 20));
            assertNull(map.put(2, 30));
            assertEquals(Integer.valueOf(30), map.put(2, 31));
            Thread.sleep(301);
            map.expireEvict();
            assertEquals(Collections.singletonMap(1, 20), new HashMap<>(map));

            assertEquals(Integer.valueOf(20), map.put(1, 20));
            Thread.sleep(301);
            map.expireEvict();
            assertTrue(map.isEmpty());
        } finally {
            db.close();
        }
    }
}
