package games.brennan.dungeonperks.perks.effects.crafter;

/**
 * Names for enchantment levels past X. Vanilla's lang files stop at {@code enchantment.level.10}, so
 * an Unbreaking XI from Enchant Max would show the raw key; {@code client.ClientLanguageEnchantLevelMixin}
 * answers any missing {@code enchantment.level.N} with {@link #roman}. Pure, for unit tests.
 */
public final class EnchantLevelNames {

    /** The lang key prefix vanilla names enchantment levels with. */
    public static final String LEVEL_KEY_PREFIX = "enchantment.level.";

    private static final int[] VALUES = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
    private static final String[] NUMERALS = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};

    private EnchantLevelNames() {}

    /** {@code n} in Roman numerals (XI, XXIV, CCLV); thousands repeat M. Empty for 0 or less. */
    public static String roman(int n) {
        StringBuilder out = new StringBuilder();
        int rest = n;
        for (int i = 0; i < VALUES.length && rest > 0; i++) {
            while (rest >= VALUES[i]) {
                out.append(NUMERALS[i]);
                rest -= VALUES[i];
            }
        }
        return out.toString();
    }

    /** The level an {@code enchantment.level.N} key names, or 0 for any other key. */
    public static int levelOf(String key) {
        if (key == null || !key.startsWith(LEVEL_KEY_PREFIX)) return 0;
        String digits = key.substring(LEVEL_KEY_PREFIX.length());
        if (digits.isEmpty() || digits.length() > 9) return 0;
        for (int i = 0; i < digits.length(); i++) {
            if (!Character.isDigit(digits.charAt(i))) return 0;
        }
        return Integer.parseInt(digits);
    }

    /** What a missing {@code key} should read: its Roman numeral for a level key, else null (leave vanilla's). */
    public static String fallbackFor(String key) {
        int level = levelOf(key);
        return level > 0 ? roman(level) : null;
    }
}
