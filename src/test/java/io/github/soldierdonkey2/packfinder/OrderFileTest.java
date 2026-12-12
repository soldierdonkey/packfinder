package io.github.soldierdonkey2.packfinder;

import org.junit.jupiter.api.Test;

import java.io.StringReader;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OrderFileTest {
    private static OrderFile parse(String json) {
        return OrderFile.parse(new StringReader(json));
    }

    @Test
    void loadOrderOnlyWorksAsBefore() {
        OrderFile file = parse("{\"loadOrder\": [\"a.zip\", \"@fabric\", \"b\"]}");
        assertEquals(List.of("a.zip", "@fabric", "b"), file.loadOrder());
        assertEquals(Set.of(), file.exclude());
    }

    @Test
    void bothKeys() {
        OrderFile file = parse("{\"loadOrder\": [\"a\"], \"exclude\": [\"Quark Programmer Art.zip\", \"x\"]}");
        assertEquals(List.of("a"), file.loadOrder());
        assertEquals(Set.of("Quark Programmer Art.zip", "x"), file.exclude());
        assertEquals(List.of(), file.excludedButListed());
    }

    @Test
    void excludeOnly() {
        OrderFile file = parse("{\"exclude\": [\"x\"]}");
        assertEquals(List.of(), file.loadOrder());
        assertEquals(Set.of("x"), file.exclude());
    }

    @Test
    void excludedNameInLoadOrderIsReportedOnce() {
        OrderFile file = parse("{\"loadOrder\": [\"x\", \"a\", \"x\"], \"exclude\": [\"x\"]}");
        assertEquals(List.of("x"), file.excludedButListed());
    }

    @Test
    void malformedFilesThrow() {
        assertThrows(RuntimeException.class, () -> parse("[\"a\"]"));
        assertThrows(RuntimeException.class, () -> parse("{\"exclude\": \"x\"}"));
        assertThrows(RuntimeException.class, () -> parse("{\"loadOrder\": [{\"a\": 1}]}"));
    }
}
