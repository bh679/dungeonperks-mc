package games.brennan.dungeonperks.client.perks;

import games.brennan.dungeonperks.perks.PerksMod;
import games.brennan.dungeonperks.perks.Perks;
import games.brennan.dungeonperks.perks.effects.warlock.PerkThrow;
import games.brennan.dungeonperks.perks.effects.warlock.ThrowableItems;
import games.brennan.dungeonperks.perks.effects.warlock.WarlockPerks;
import games.brennan.dungeonperks.perks.effects.warlock.WarlockPerks.ThrowKind;
import games.brennan.dungeonperks.perks.effects.warlock.WarlockPerks.ThrowOutcome;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Throwables' hover text: while the perk is active, an item it lets you throw says what the throw does and
 * how much it hurts at the points held, once that item has been thrown in any life ({@link ThrowsSeenClient}).
 * Until then it only says it is throwable. Purple is what the perk adds; what the item does without it is gray.
 */
@EventBusSubscriber(modid = PerksMod.MOD_ID, value = Dist.CLIENT)
public final class ThrowableTooltip {

    static final String KEY = "tooltip.dungeontrain.throw.";
    static final String UNSEEN_KEY = KEY + "unseen";
    private static final String DAMAGE_KEY = "gui.dungeontrain.perks.stat.damage";
    private static final String SECONDS_KEY = "gui.dungeontrain.perks.stat.unit.seconds";
    private static final String HEART = " ♥";
    static final int PERK_COLOUR = 0xB48CFF;

    private ThrowableTooltip() {}

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        Player player = event.getEntity();
        PerkThrow thrown = ThrowableItems.of(event.getItemStack());
        if (player == null || thrown == null) return;
        int points = Perks.rank(player, WarlockPerks.THROWABLES);
        if (points <= 0) return;
        List<Component> tooltip = event.getToolTip();
        tooltip.addAll(Math.min(1, tooltip.size()), ThrowsSeenClient.has(thrown) ? lines(thrown, points) : unseen());
    }

    /** All an item says until it has been thrown. */
    static List<Component> unseen() {
        return List.of(Component.translatable(UNSEEN_KEY).withColor(PERK_COLOUR));
    }

    /** What the throw does, and its damage when it has any, at {@code points}. */
    static List<Component> lines(PerkThrow thrown, int points) {
        List<Component> lines = new ArrayList<>();
        for (Component effect : effects(thrown, points)) {
            lines.add(isVanilla(thrown) ? effect.copy().withStyle(ChatFormatting.GRAY) : effect.copy().withColor(PERK_COLOUR));
        }
        if (thrown.kind() != null) {
            lines.add(Component.translatable(DAMAGE_KEY).append(" " + hearts(thrown.kind(), points) + HEART).withColor(PERK_COLOUR));
        }
        return List.copyOf(lines);
    }

    /** Whether the throw's effect is one the item has without the perk: only a wind charge's push. */
    private static boolean isVanilla(PerkThrow thrown) {
        return thrown == PerkThrow.WIND_CHARGE;
    }

    static List<Component> effects(PerkThrow thrown, int points) {
        if (thrown == PerkThrow.ENDER_PEARL) {
            return List.of(Component.translatable(KEY + "ender_pearl",
                StatChips.number(WarlockPerks.pearlSwapHealth(points) / 2.0) + HEART));
        }
        ThrowKind kind = thrown.kind();
        ThrowOutcome outcome = WarlockPerks.throwOutcome(kind, points);
        Component time = Component.translatable(SECONDS_KEY, StatChips.number(outcome.ticks() / 20.0));
        String blast = StatChips.number(outcome.blastPower());
        return switch (kind) {
            case SNOWBALL, SLIMEBALL, MAGMA_CREAM, NETHER_BRICK -> List.of(line(kind, time));
            case CLAY_BALL -> List.of(timed(MobEffects.DIG_SLOWDOWN, outcome.level(), time));
            case FIRE_CHARGE -> List.of(line(kind, blast));
            case EGG -> List.of(line(kind, time,
                StatChips.number(WarlockPerks.eggChancePercent(points, WarlockPerks.EGG_CHANCE_SHOWN_HEALTH))));
            case WIND_CHARGE -> List.of(line(kind));
            case WITHER_SKULL -> List.of(line(ThrowKind.FIRE_CHARGE, blast), timed(MobEffects.WITHER, outcome.level(), time));
        };
    }

    /** A potion effect, its level and how long it lasts: "Wither II 10s". */
    private static Component timed(Holder<MobEffect> effect, int level, Component time) {
        return Component.translatable(KEY + "effect", ThrowablesPane.effect(effect, level), time);
    }

    private static Component line(ThrowKind kind, Object... args) {
        return Component.translatable(KEY + kind.name().toLowerCase(Locale.ROOT), args);
    }

    /** The hearts a hit takes: a wind charge's own half heart is on top of the throw's. */
    static String hearts(ThrowKind kind, int points) {
        float hp = WarlockPerks.throwOutcome(kind, points).damageHp()
            + (kind == ThrowKind.WIND_CHARGE ? WarlockPerks.WIND_CHARGE_DAMAGE : 0f);
        return StatChips.number(hp / 2.0);
    }
}
