package games.brennan.dungeonperks.perks.effects.knight;

import games.brennan.dungeonperks.perks.BuiltPerks;
import games.brennan.dungeonperks.perks.aura.AuraCustomEffect;
import games.brennan.dungeonperks.perks.aura.AuraDef;
import games.brennan.dungeonperks.perks.aura.AuraDraws;
import games.brennan.dungeonperks.perks.aura.AuraLadder;
import games.brennan.dungeonperks.perks.aura.AuraTicker;
import games.brennan.dungeonperks.perks.aura.Auras;
import games.brennan.playermob.entity.PlayerMobEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.Tags;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Knight tier 2 perk "Debuff Aura" (Brennan, 2026-10-29): the Lover's Aura turned on enemies, run by
 * the shared {@code perks/aura} machinery with its own pool, ladder and targets.
 *
 * <p>Hostile mobs within a debuff's range get it, topped up every second with a 6 s tail. PlayerMobs
 * and neutral mobs only while aggressive toward the Knight; bosses never. Pool: Weakness, Slowness, Harm,
 * Glowing, drawn per life. Harm (Brennan, 2026-12-22) gives each mob whichever hurts it ({@link #harm}):
 * undead take vanilla Healing each second, others get Poison, mobs Poison cannot touch get Wither. Poison
 * and Wither stop at half a heart ({@link DebuffAuraEvents}); Healing does not. Lives drawn before Harm read
 * their Poison and Wither as Harm ({@link #ALIASES}).</p>
 *
 * <p>Ladder ({@link #shape}): the first debuff enters at 2 blocks and grows to 3 (Brennan, 2026-12-22; was 1
 * growing to 4). After that each new debuff enters at 2 and gains a block a point until it matches the others, then one point adds a
 * block to all, then the next debuff enters. With all four owned, +1 to all alternates with a level
 * round. No cap. Glowing (Brennan, 2026-12-22) is never drawn first, enters at the others' range, and the
 * next point goes straight to the next debuff (or level round), so it costs no range points.</p>
 */
public final class DebuffAura {

    public static final String ID = "debuff-aura";

    /** Poison, Wither or Healing, whichever hurts the mob. Not a registered effect: the aura applies it. */
    public static final ResourceLocation HARM = ResourceLocation.fromNamespaceAndPath("dungeontrain", "harm");

    public static final List<ResourceLocation> POOL = List.of(
        mc("weakness"), mc("slowness"), HARM, mc("glowing"));
    /** Lives drawn before Harm held Poison and Wither as their own debuffs: both read as Harm. */
    static final Map<ResourceLocation, ResourceLocation> ALIASES = Map.of(mc("poison"), HARM, mc("wither"), HARM);
    static final AuraCustomEffect HARM_EFFECT = new AuraCustomEffect(mc("poison"),
        "gui.dungeontrain.perks.aura.effect.harm", "gui.dungeontrain.perks.aura.effect.harm.desc", DebuffAura::harm);
    static final ResourceLocation GLOWING = mc("glowing");
    /** Glowing's amplifier changes nothing, so level rounds skip it. */
    public static final Set<ResourceLocation> NO_LEVELS = Set.of(GLOWING);
    /** What the first draw may be: anything but Glowing. */
    static final List<ResourceLocation> FIRST = List.of(mc("weakness"), mc("slowness"), HARM);

    static final int POOL_SIZE = 4;
    /** Range a new debuff enters at (Glowing excepted, which enters at the others' range). */
    static final int ENTERS_AT = 2;
    /** Range the first debuff grows to before the second enters. */
    static final int FIRST_GROWS_TO = 3;
    /** Seven seconds a copy, topped up in its last second: it fades about six seconds after a mob leaves. */
    static final int DURATION_TICKS = 140;
    static final int TOP_UP_TICKS = 20;
    static final int CHIP_COLOUR = 0xD95B5B;

    public static final AuraLadder LADDER = new AuraLadder() {
        @Override
        public Shape shape(int rank) {
            return DebuffAura.shape(rank);
        }

        @Override
        public Shape shape(int rank, AuraDraws draws) {
            return DebuffAura.shape(rank, draws);
        }
    };

    private DebuffAura() {}

    /** Marks Debuff Aura built and registers its aura; its chips come from the aura, not stats. */
    static void declare() {
        BuiltPerks.markBuilt(ID);
        Auras.register(def());
    }

    public static AuraDef def() {
        return new AuraDef(ID, POOL, FIRST, NO_LEVELS, LADDER, DURATION_TICKS, TOP_UP_TICKS,
            true, DebuffAura::isTarget, "debuff", CHIP_COLOUR, Map.of(HARM, HARM_EFFECT), ALIASES);
    }

    /** What Harm gives a mob, by what hurts it. */
    enum HarmKind { HEALING, POISON, WITHER }

    static HarmKind harmKind(boolean undead, boolean poisonable) {
        if (undead) return HarmKind.HEALING;
        return poisonable ? HarmKind.POISON : HarmKind.WITHER;
    }

    /** Harm on one target: vanilla instant Healing on undead (the Knight gets the kill), else Poison or Wither. */
    static void harm(AuraDef def, LivingEntity owner, LivingEntity target, int amplifier) {
        boolean poisonable = target.canBeAffected(new MobEffectInstance(MobEffects.POISON));
        switch (harmKind(target.isInvertedHealAndHarm(), poisonable)) {
            case HEALING -> MobEffects.HEAL.value().applyInstantenousEffect(owner, owner, target, amplifier, 1.0);
            case POISON -> AuraTicker.give(def, target, MobEffects.POISON, amplifier);
            case WITHER -> AuraTicker.give(def, target, MobEffects.WITHER, amplifier);
        }
    }

    /** The shape at {@code rank} with nothing drawn yet: every debuff to come counts as an ordinary one. */
    public static AuraLadder.Shape shape(int rank) {
        return shape(rank, AuraDraws.EMPTY);
    }

    /**
     * The ranges (oldest debuff first) and level rounds at {@code rank}, played forward point by point. A debuff
     * after the first that {@code draws} shows is Glowing enters at the first debuff's range, and the next point
     * moves on as if it had just added a block to all.
     */
    public static AuraLadder.Shape shape(int rank, AuraDraws draws) {
        if (rank <= 0) return AuraLadder.Shape.NONE;
        List<Integer> ranges = new ArrayList<>();
        int levelUps = 0;
        boolean lastWasAll = false;
        for (int p = 1; p <= rank; p++) {
            int count = ranges.size();
            if (count == 0) {
                ranges.add(ENTERS_AT);
            } else if (count == 1 && ranges.get(0) < FIRST_GROWS_TO) {
                ranges.set(0, ranges.get(0) + 1);
            } else if (count > 1 && ranges.get(count - 1) < ranges.get(0)) {
                ranges.set(count - 1, ranges.get(count - 1) + 1);
            } else if (count < POOL_SIZE && (count == 1 || lastWasAll)) {
                boolean glowing = count < draws.effects().size() && GLOWING.equals(draws.effects().get(count));
                ranges.add(glowing ? ranges.get(0) : ENTERS_AT);
                lastWasAll = glowing;
            } else if (count == POOL_SIZE && lastWasAll) {
                levelUps++;
                lastWasAll = false;
            } else {
                ranges.replaceAll(r -> r + 1);
                lastWasAll = true;
            }
        }
        return new AuraLadder.Shape(ranges.stream().mapToInt(Integer::intValue).toArray(), levelUps);
    }

    /**
     * Who the Knight's debuffs land on: hostile mobs; PlayerMobs and neutral mobs (spiders and piglins
     * included) only while they are aggressive toward the Knight. Never a player, a pet, or a boss.
     */
    static boolean isTarget(LivingEntity owner, LivingEntity e) {
        if (owner instanceof PlayerMobEntity echo) return isEchoTarget(echo, e);
        if (e == owner || !e.isAlive() || e.isSpectator() || e instanceof Player) return false;
        if (isBoss(e.getType()) || games.brennan.dungeonperks.perks.effects.warlock.minion.Minions.isMinion(e)) return false;
        if (e instanceof OwnableEntity pet && pet.getOwnerUUID() != null) return false;
        if (e instanceof PlayerMobEntity || e instanceof NeutralMob || NATURALLY_NEUTRAL.contains(e.getType())) {
            return isAggressiveToward(e, owner);
        }
        return e instanceof Enemy;
    }

    /** An echo's debuffs land only on what it is fighting: its target, players included, and mobs after it. */
    private static boolean isEchoTarget(PlayerMobEntity echo, LivingEntity e) {
        if (e == echo || !e.isAlive() || e.isSpectator() || isBoss(e.getType())) return false;
        if (e instanceof Player player && player.isCreative()) return false;
        return echo.getTarget() == e || e instanceof Mob mob && mob.getTarget() == echo;
    }

    /** Hostile by class but calm until provoked (spiders in daylight, piglins when you wear gold). */
    private static final Set<EntityType<?>> NATURALLY_NEUTRAL =
        Set.of(EntityType.SPIDER, EntityType.CAVE_SPIDER, EntityType.PIGLIN);

    /** Targeting the Knight, or a neutral mob angry at them. */
    static boolean isAggressiveToward(LivingEntity e, LivingEntity owner) {
        if (e instanceof Mob mob && mob.getTarget() == owner) return true;
        return e instanceof NeutralMob neutral && neutral.isAngryAt(owner);
    }

    static boolean isBoss(EntityType<?> type) {
        return type == EntityType.WITHER || type == EntityType.ENDER_DRAGON || type == EntityType.WARDEN
            || type.is(Tags.EntityTypes.BOSSES);
    }

    private static ResourceLocation mc(String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }
}
