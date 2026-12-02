package org.mapdb.serializer;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import org.mapdb.Serializer;

import java.util.Arrays;
import java.util.Comparator;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

@RunWith(Parameterized.class)
public class SerializerStringNonemptyNullSearchTest {
    @Parameterized.Parameters(name = "{0}")
    public static Iterable<Object[]> serializers() {
        return Arrays.asList(new Object[][] {
                {"plain", Serializer.STRING},
                {"delta", Serializer.STRING_DELTA},
                {"originalHash", Serializer.STRING_ORIGHASH}
        });
    }

    private final GroupSerializer<String> serializer;

    public SerializerStringNonemptyNullSearchTest(String name, GroupSerializer<String> serializer) {
        this.serializer = serializer;
    }

    @Test
    public void nonemptyNullSearchPreservesComparatorFailure() {
        Object stored = serializer.valueArrayFromArray(new String[] {"value"});
        for (Comparator<String> comparator : Arrays.asList(Serializer.STRING,
                Serializer.STRING_DELTA, Serializer.STRING_ORIGHASH,
                Comparator.<String>naturalOrder(), Comparator.<String>reverseOrder())) {
            NullPointerException expected = assertThrows(NullPointerException.class,
                    () -> comparator.compare(null, "value"));
            NullPointerException actual = assertThrows(NullPointerException.class,
                    () -> serializer.valueArraySearch(stored, null, comparator));
            assertEquals(expected.getClass(), actual.getClass());
            assertEquals("A null query must retain the comparator's complete failure message",
                    expected.getMessage(), actual.getMessage());
        }
    }
}
