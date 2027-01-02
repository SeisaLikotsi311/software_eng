package com.seisa.scc.bonus;

import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Checks that {@link BonusFactory} maps codes to bonuses and rejects unknown ones. */
class BonusFactoryTest {
    private final BonusFactory factory = new BonusFactory();

    @Test
    void createsTheBonusForEachCode() {
        List<Bonus> bonuses = factory.createAll(factory.codes());

        assertEquals(List.of("NEW_LOGO", "TARGET"), factory.codes());
        assertInstanceOf(NewLogoBonus.class, bonuses.get(0));
        assertInstanceOf(TargetBonus.class, bonuses.get(1));
    }

    /** Otherwise a repeated code would pay the same bonus twice. */
    @Test
    void usesARepeatedCodeOnce() {
        assertEquals(1, factory.createAll(List.of("TARGET", "TARGET")).size());
    }

    @Test
    void createsNothingWithoutCodes() {
        assertEquals(List.of(), factory.createAll(List.of()));
    }

    @Test
    void rejectsUnknownAndMissingCodes() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> factory.createAll(List.of("TARGET", "GOLD")));

        assertEquals("Unknown bonus code: GOLD", error.getMessage());
        assertThrows(IllegalArgumentException.class,
                () -> factory.createAll(Collections.singletonList(null)));
    }
}
