package org.mapdb.serializer;

import org.junit.Test;
import org.mapdb.Serializer;

import java.nio.charset.StandardCharsets;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.Arrays;
import java.util.Comparator;
import java.io.File;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class SerializerStringSearchAllocationTest {

    @Test(timeout = 15000)
    public void largeSearchFitsTheExistingValuesAndQuery() throws Exception {
        Process child = new ProcessBuilder(
                System.getProperty("java.home") + File.separator + "bin" + File.separator + "java",
                "-Xmx24m", "-XX:+UseSerialGC", "-XX:NewRatio=15", "-cp", System.getProperty("java.class.path"),
                SerializerStringSearchAllocationTest.class.getName()).redirectErrorStream(true).start();
        try {
            assertTrue("Large-search child must finish within 15 seconds", child.waitFor(15, TimeUnit.SECONDS));
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int count;
            while ((count = child.getInputStream().read(buffer)) != -1) bytes.write(buffer, 0, count);
            String output = new String(bytes.toByteArray(), StandardCharsets.UTF_8);
            assertEquals("Every serializer and overload must search within the 24 MiB heap:\n" + output,
                    0, child.exitValue());
            assertEquals("SEARCH_COMPLETE\nSEARCH_COMPLETE\nSEARCH_COMPLETE\n" +
                    "SEARCH_COMPLETE\nSEARCH_COMPLETE\nSEARCH_COMPLETE\n", output);
        } finally {
            if (child.isAlive()) {
                child.destroyForcibly();
                assertTrue("Large-search child must stop", child.waitFor(5, TimeUnit.SECONDS));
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
        // Each case needs the same constrained heap. Run them in order in one
        // child so repeated JVM startup does not consume the existing test bound.
        for (String serializer : new String[]{"plain", "delta", "originalHash"}) {
            for (String mode : new String[]{"natural", "comparator"}) search(serializer, mode, System.out);
        }
    }

    private static void search(String kind, String mode, PrintStream output) {
        GroupSerializer<String> serializer = kind.equals("plain") ? Serializer.STRING :
                kind.equals("delta") ? Serializer.STRING_DELTA : Serializer.STRING_ORIGHASH;
        String query = largeQuery();
        assertEquals(4194304, query.length());
        Object values = serializer.valueArrayFromArray(new String[]{query});
        assertTrue("Large searches require a heap no larger than 24 MiB",
                Runtime.getRuntime().maxMemory() <= 24L * 1024 * 1024);
        // Both caller-owned inputs stay live through every search. A third whole
        // character copy cannot fit beside them in this fixed heap.
        for (int iteration = 0; iteration < 20; iteration++) {
            int result = mode.equals("natural") ? serializer.valueArraySearch(values, query) :
                    serializer.valueArraySearch(values, query, serializer);
            assertEquals("Every large string search must find its exact index", 0, result);
        }
        assertEquals("The query remains available to its caller", '\u0100', query.charAt(query.length() - 1));
        assertEquals("The stored values remain available to their caller", 1, serializer.valueArraySize(values));
        output.print("SEARCH_COMPLETE\n");
    }

    private static String largeQuery() {
        String text = "\u0100";
        for (int power = 0; power < 22; power++) text = text.concat(text);
        return text;
    }
}
