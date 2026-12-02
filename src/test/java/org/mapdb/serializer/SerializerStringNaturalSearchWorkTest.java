package org.mapdb.serializer;

import com.sun.management.ThreadMXBean;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import org.mapdb.Serializer;

import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.Comparator;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

@RunWith(Parameterized.class)
public class SerializerStringNaturalSearchWorkTest {
    @Parameterized.Parameters(name = "{0}/mode{1}")
    public static Iterable<Object[]> scenarios() {
        return Arrays.asList(new Object[][] {
                {"plain", 0}, {"plain", 1}, {"plain", 2},
                {"delta", 0}, {"delta", 1}, {"delta", 2},
                {"originalHash", 0}, {"originalHash", 1}, {"originalHash", 2},
        });
    }

    private final GroupSerializer<String> serializer;
    private final int mode;

    public SerializerStringNaturalSearchWorkTest(String kind, int mode) {
        serializer = kind.equals("plain") ? Serializer.STRING
                : kind.equals("delta") ? Serializer.STRING_DELTA : Serializer.STRING_ORIGHASH;
        this.mode = mode;
    }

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
        Object stored = serializer.valueArrayFromArray(values);
        long thread = Thread.currentThread().getId();
        long before = bean.getThreadAllocatedBytes(thread);
        int sum = 0;
        for (int query = 0; query < 1024; query++) {
            String key = values[query % values.length];
            int result = mode == 0 ? serializer.valueArraySearch(stored, key)
                    : serializer.valueArraySearch(stored, key,
                    mode == 1 ? serializer : Comparator.<String>naturalOrder());
            assertEquals("Every natural-order search must find its exact index",
                    query % values.length, result);
            sum += result;
        }
        long allocated = bean.getThreadAllocatedBytes(thread) - before;
        assertEquals("Every natural-order search must find its exact index", 65024, sum);
        assertTrue("Natural string search allocated " + allocated
                + " bytes for 1024 existing queries; expected at most 1048576 bytes without copying stored characters",
                allocated >= 0 && allocated <= 1048576L);
    }
}
