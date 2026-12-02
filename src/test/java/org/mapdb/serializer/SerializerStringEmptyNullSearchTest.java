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
public class SerializerStringEmptyNullSearchTest {
    @Parameterized.Parameters(name = "{0}")
    public static Iterable<Object[]> serializers() {
        return Arrays.asList(new Object[][] {
                {"plain", Serializer.STRING},
                {"delta", Serializer.STRING_DELTA},
                {"originalHash", Serializer.STRING_ORIGHASH}
        });
    }

    private final GroupSerializer<String> serializer;

    public SerializerStringEmptyNullSearchTest(String name, GroupSerializer<String> serializer) {
        this.serializer = serializer;
    }

    @Test
    public void emptyNullSearchPreservesBothOverloadContracts() {
        Object empty = serializer.valueArrayEmpty();
        NullPointerException expected = legacyNullKeyFailure(null);
        NullPointerException actual = assertThrows(NullPointerException.class,
                () -> serializer.valueArraySearch(empty, null));
        assertEquals(expected.getClass(), actual.getClass());
        assertEquals("The direct overload must preserve the complete original JDK diagnostic",
                expected.getMessage(), actual.getMessage());

        for (Comparator<String> comparator : Arrays.asList(Serializer.STRING,
                Serializer.STRING_DELTA, Serializer.STRING_ORIGHASH,
                Comparator.<String>naturalOrder(), Comparator.<String>reverseOrder(), null)) {
            assertEquals("An empty comparator search must not inspect the null key or comparator",
                    -1, serializer.valueArraySearch(empty, null, comparator));
        }
    }

    private static NullPointerException legacyNullKeyFailure(String key) {
        try {
            // The JDK controls null-call diagnostics (null on Java 8, helpful text on newer JDKs).
            // Compare the complete message from the operation the old direct overload performed.
            key.toCharArray();
            throw new AssertionError("A null String must reject toCharArray");
        } catch (NullPointerException expected) {
            return expected;
        }
    }
}
