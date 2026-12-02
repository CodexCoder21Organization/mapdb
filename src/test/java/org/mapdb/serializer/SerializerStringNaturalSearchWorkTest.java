package org.mapdb.serializer;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import org.mapdb.Serializer;

import java.util.Arrays;
import java.util.Comparator;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.concurrent.TimeUnit;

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
    public void naturalSearchFitsItsCallerOwnedInputs() throws Exception {
        String[] values = new String[128];
        char[] prefix = new char[8192];
        Arrays.fill(prefix, 'x');
        for (int index = 0; index < values.length; index++) {
            values[index] = new String(prefix) + (char) index;
        }
        Object stored = serializer.valueArrayFromArray(values);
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
        assertEquals("Every natural-order search must find its exact index", 65024, sum);
        Process child = new ProcessBuilder(
                System.getProperty("java.home") + File.separator + "bin" + File.separator + "java",
                "-Xmx24m", "-XX:+UseSerialGC", "-XX:NewRatio=15", "-cp", System.getProperty("java.class.path"),
                SerializerStringNaturalSearchWorkTest.class.getName(),
                serializer == Serializer.STRING ? "plain" : serializer == Serializer.STRING_DELTA ? "delta" : "originalHash",
                Integer.toString(mode)).redirectErrorStream(true).start();
        try {
            assertTrue("Natural-search child must finish within 15 seconds", child.waitFor(15, TimeUnit.SECONDS));
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int count;
            while ((count = child.getInputStream().read(buffer)) != -1) bytes.write(buffer, 0, count);
            String output = bytes.toString("UTF-8");
            assertEquals("Natural search must fit its caller-owned inputs in 24 MiB:\n" + output, 0, child.exitValue());
            assertEquals("NATURAL_SEARCH_COMPLETE\n", output);
        } finally {
            if (child.isAlive()) {
                child.destroyForcibly();
                assertTrue("Natural-search child must stop", child.waitFor(5, TimeUnit.SECONDS));
            }
        }
    }

    public static void main(String[] args) {
        GroupSerializer<String> serializer = args[0].equals("plain") ? Serializer.STRING
                : args[0].equals("delta") ? Serializer.STRING_DELTA : Serializer.STRING_ORIGHASH;
        int mode = Integer.parseInt(args[1]);
        assertTrue("Natural-search child heap must be at most 24 MiB",
                Runtime.getRuntime().maxMemory() <= 24L * 1024 * 1024);
        String query = largeQuery();
        assertEquals(4194304, query.length());
        Object stored = serializer.valueArrayFromArray(new String[]{query});
        for (int iteration = 0; iteration < 20; iteration++) {
            int result = mode == 0 ? serializer.valueArraySearch(stored, query)
                    : serializer.valueArraySearch(stored, query,
                    mode == 1 ? serializer : Comparator.<String>naturalOrder());
            assertEquals("Every natural-order search must find its exact index", 0, result);
        }
        assertEquals('\u0100', query.charAt(query.length() - 1));
        assertEquals(1, serializer.valueArraySize(stored));
        System.out.print("NATURAL_SEARCH_COMPLETE\n");
    }
    private static String largeQuery() {
        String text = "\u0100";
        for (int power = 0; power < 22; power++) text = text.concat(text);
        return text;
    }
}
