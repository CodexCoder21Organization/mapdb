package org.mapdb.serializer;

import org.junit.Test;
import org.mapdb.Serializer;

import java.util.Arrays;
import java.util.Comparator;

import static org.junit.Assert.assertEquals;

public class SerializerStringSubclassSearchTest {
    @Test
    public void explicitNaturalComparatorDoesNotUseSubclassDirectSearchOrdering() {
        SerializerString serializer = new SerializerString() {
            @Override
            public int compare(String first, String second) {
                return first.compareToIgnoreCase(second);
            }

            @Override
            public int valueArraySearch(Object keys, String key) {
                return super.valueArraySearch(keys, key, this);
            }
        };
        String[] values = {"a", "b"};
        Object stored = serializer.valueArrayFromArray(values);
        for (String key : new String[] {"A", "a", "B", "b", "C", "c"}) {
            int caseInsensitive = Arrays.binarySearch(values, key, String.CASE_INSENSITIVE_ORDER);
            assertEquals("The subclass's direct search must keep its own ordering",
                    caseInsensitive, serializer.valueArraySearch(stored, key));
            assertEquals("A caller-supplied subclass comparator must keep its own ordering",
                    caseInsensitive, serializer.valueArraySearch(stored, key, serializer));
            for (Comparator<String> comparator : Arrays.asList(Serializer.STRING,
                    Serializer.STRING_DELTA, Serializer.STRING_ORIGHASH,
                    Comparator.<String>naturalOrder())) {
                assertEquals("The explicit natural comparator must determine the search ordering for " + key,
                        Arrays.binarySearch(values, key), serializer.valueArraySearch(stored, key, comparator));
            }
        }
    }
}
