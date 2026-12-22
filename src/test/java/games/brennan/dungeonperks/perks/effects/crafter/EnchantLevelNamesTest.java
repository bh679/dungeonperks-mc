package games.brennan.dungeonperks.perks.effects.crafter;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class EnchantLevelNamesTest {

    @Test
    @DisplayName("Roman numerals for levels past X")
    void roman() {
        assertEquals("I", EnchantLevelNames.roman(1));
        assertEquals("IV", EnchantLevelNames.roman(4));
        assertEquals("IX", EnchantLevelNames.roman(9));
        assertEquals("XI", EnchantLevelNames.roman(11));
        assertEquals("XXIV", EnchantLevelNames.roman(24));
        assertEquals("XLIX", EnchantLevelNames.roman(49));
        assertEquals("XCIX", EnchantLevelNames.roman(99));
        assertEquals("CCLV", EnchantLevelNames.roman(255));
        assertEquals("MMMCMXCIX", EnchantLevelNames.roman(3999));
        assertEquals("", EnchantLevelNames.roman(0));
    }

    @Test
    @DisplayName("only enchantment.level.N keys get a numeral")
    void fallbackFor() {
        assertEquals("XI", EnchantLevelNames.fallbackFor("enchantment.level.11"));
        assertEquals("CCLV", EnchantLevelNames.fallbackFor("enchantment.level.255"));
        assertNull(EnchantLevelNames.fallbackFor("enchantment.level.0"));
        assertNull(EnchantLevelNames.fallbackFor("enchantment.level."));
        assertNull(EnchantLevelNames.fallbackFor("enchantment.level.1x"));
        assertNull(EnchantLevelNames.fallbackFor("enchantment.level.99999999999"));
        assertNull(EnchantLevelNames.fallbackFor("enchantment.minecraft.unbreaking"));
        assertNull(EnchantLevelNames.fallbackFor(null));
    }
}
