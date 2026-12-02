package org.mapdb.serializer;

import com.sun.management.ThreadMXBean;
import org.junit.Test;
import org.mapdb.Serializer;

import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.Comparator;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class SerializerStringNaturalSearchWorkTest {
    @Test
    public void naturalSearchDoesNotCopyStoredCharacters() {
        ThreadMXBean bean = (ThreadMXBean) ManagementFactory.getThreadMXBean();
        assertTrue("The JVM must support public thread-allocation measurements", bean.isThreadAllocatedMemorySupported());
        bean.setThreadAllocatedMemoryEnabled(true);
        String[] values = new String[128];
        char[] prefix = new char[8192];
        Arrays.fill(prefix, 'x');
        for (int index = 0; index < values.length; index++) {
            values[index] = new String(prefix) + (char) index;
        }
        for (GroupSerializer<String> serializer : new GroupSerializer[]{
                Serializer.STRING, Serializer.STRING_DELTA, Serializer.STRING_ORIGHASH}) {
            Object stored = serializer.valueArrayFromArray(values);
            for (int mode = 0; mode < 3; mode++) {
                long thread = Thread.currentThread().getId();
                long before = bean.getThreadAllocatedBytes(thread);
                int sum = 0;
                for (int query = 0; query < 1024; query++) {
                    String key = values[query % values.length];
                    sum += mode == 0 ? serializer.valueArraySearch(stored, key)
                            : serializer.valueArraySearch(stored, key,
                            mode == 1 ? serializer : Comparator.<String>naturalOrder());
                }
                long allocated = bean.getThreadAllocatedBytes(thread) - before;
                assertEquals("Every natural-order search must find its exact index", 65024, sum);
                assertTrue("Natural string search allocated " + allocated
                        + " bytes for 1024 existing queries; expected at most 1048576 bytes without copying stored characters",
                        allocated >= 0 && allocated <= 1048576L);
            }
        }
    }
}
