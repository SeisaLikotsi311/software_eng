package com.seisa.scc.bonus;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Creates bonuses from their codes.
 *
 * <p>This is the same Factory idea as {@code CommissionPlanFactory}. The web API
 * receives codes such as {@code TARGET} and turns them into {@link Bonus} objects
 * here. Adding a bonus means writing the class and adding one entry.
 */
public final class BonusFactory {
    /** One entry per bonus, in the order the codes are offered to users. */
    private final Map<String, Supplier<Bonus>> creators = new LinkedHashMap<>();

    /** Registers every bonus the app knows about. */
    public BonusFactory() {
        creators.put(NewLogoBonus.CODE, NewLogoBonus::new);
        creators.put(TargetBonus.CODE, TargetBonus::new);
    }

    /** Returns every valid bonus code. */
    public List<String> codes() {
        return List.copyOf(creators.keySet());
    }

    /**
     * Creates one bonus for each different code. A repeated code is used once, so
     * sending {@code TARGET} twice cannot pay the target bonus twice.
     *
     * @param bonusCodes codes of the bonuses to apply; may be empty
     * @return the matching bonuses
     * @throws IllegalArgumentException when any code is {@code null} or unknown
     */
    public List<Bonus> createAll(Collection<String> bonusCodes) {
        return bonusCodes.stream().distinct().map(this::create).toList();
    }

    /** Creates the bonus for one code, or fails with a message that names it. */
    private Bonus create(String bonusCode) {
        Supplier<Bonus> creator = creators.get(bonusCode);
        if (creator == null) {
            throw new IllegalArgumentException("Unknown bonus code: " + bonusCode);
        }
        return creator.get();
    }
}
