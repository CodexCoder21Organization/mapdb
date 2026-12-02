package org.mapdb.serializer;

import org.junit.Test;
import org.mapdb.Serializer;
import com.sun.management.ThreadMXBean;

import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.Arrays;
import java.util.Comparator;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class SerializerStringSearchAllocationTest {

    @Test(timeout = 15000)
    public void largeSearchFitsTheExistingValuesAndQuery() throws Exception {
        for (String serializer : new String[]{"plain", "delta", "originalHash"}) {
            for (String mode : new String[]{"natural", "comparator"}) {
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                try (PrintStream output = new PrintStream(bytes, true, "UTF-8")) {
                    search(serializer, mode, output);
                }
                assertEquals("SEARCH_COMPLETE\n", new String(bytes.toByteArray(), StandardCharsets.UTF_8));
            }
        }
    }

    @Test
    public void matchesAndInsertionPointsKeepStringOrdering() {
        String[] values = {"", "\u0000", "a", "a\u0000", "aa", "ab", "é", "\uD83C\uDF31", "\uFFFF"};
        String[] queries = {"", "\u0000", "\u0001", "a", "a\u0000", "a\u0001", "aa", "aaa", "ab", "z", "é", "\uD83C\uDF31", "\uFFFF", "\uFFFFx"};
        for (GroupSerializer<String> serializer : serializers()) {
            Object stored = serializer.valueArrayFromArray(values);
            for (String query : queries) {
                int expected = Arrays.binarySearch(values, query);
                assertEquals(query, expected, serializer.valueArraySearch(stored, query));
                assertEquals(query, expected, serializer.valueArraySearch(stored, query, serializer));
                assertEquals(query, expected, serializer.valueArraySearch(stored, query, Comparator.naturalOrder()));
            }
            assertEquals(-1, serializer.valueArraySearch(serializer.valueArrayEmpty(), "a"));
            assertEquals(-1, serializer.valueArraySearch(serializer.valueArrayEmpty(), "a", serializer));
            Object duplicates = serializer.valueArrayFromArray(new String[]{"a", "a", "a"});
            assertEquals(1, serializer.valueArraySearch(duplicates, "a"));
            String[] reversed = values.clone();
            Comparator<String> reverse = Comparator.reverseOrder();
            Arrays.sort(reversed, reverse);
            Object reverseStored = serializer.valueArrayFromArray(reversed);
            for (String query : queries) {
                assertEquals(query, Arrays.binarySearch(reversed, query, reverse),
                        serializer.valueArraySearch(reverseStored, query, reverse));
            }
        }
    }

    @Test
    public void aSubclassComparatorKeepsItsOrdering() {
        SerializerString reverse = new SerializerString() {
            @Override public int compare(String first, String second) {
                return second.compareTo(first);
            }
        };
        String[] values = {"z", "m", "a"};
        Object stored = reverse.valueArrayFromArray(values);
        for (String query : new String[]{"zz", "z", "n", "m", "b", "a", ""}) {
            assertEquals(Arrays.binarySearch(values, query, reverse),
                    reverse.valueArraySearch(stored, query, reverse));
        }
    }

    @SuppressWarnings("unchecked")
    private static GroupSerializer<String>[] serializers() {
        return new GroupSerializer[]{Serializer.STRING, Serializer.STRING_DELTA, Serializer.STRING_ORIGHASH};
    }

    public static void main(String[] args) {
        search(args[0], args[1], System.out);
    }

    private static void search(String kind, String mode, PrintStream output) {
        GroupSerializer<String> serializer = kind.equals("plain") ? Serializer.STRING :
                kind.equals("delta") ? Serializer.STRING_DELTA : Serializer.STRING_ORIGHASH;
        ThreadMXBean bean = (ThreadMXBean) ManagementFactory.getThreadMXBean();
        assertTrue("The JVM must support public thread-allocation measurements", bean.isThreadAllocatedMemorySupported());
        bean.setThreadAllocatedMemoryEnabled(true);
        String query = largeQuery();
        assertEquals(4194304, query.length());
        Object values = serializer.valueArrayFromArray(new String[]{query});
        // The original 24-MiB budget leaves less than 8 MiB beside the two
        // 8-MiB inputs. Count cumulative search allocations, including reclaimed
        // copies, rather than timing JVM startup, input preparation and searches.
        long thread = Thread.currentThread().getId();
        long before = bean.getThreadAllocatedBytes(thread);
        for (int iteration = 0; iteration < 20; iteration++) {
            int result = mode.equals("natural") ? serializer.valueArraySearch(values, query) :
                    serializer.valueArraySearch(values, query, serializer);
            assertEquals("Every large string search must find its exact index", 0, result);
        }
        long allocated = bean.getThreadAllocatedBytes(thread) - before;
        assertTrue(kind + "/" + mode + " allocated " + allocated
                        + " bytes for 20 large queries; expected less than 8388608 bytes beside the existing values and query",
                allocated >= 0 && allocated < 8388608L);
        output.print("SEARCH_COMPLETE\n");
    }

    private static String largeQuery() {
        String text = "\u0100";
        // Concatenation constructs the input without a temporary copy of the final
        // character array, keeping preparation below search's working-memory bound.
        for (int power = 0; power < 22; power++) text = text.concat(text);
        return text;
    }
}
