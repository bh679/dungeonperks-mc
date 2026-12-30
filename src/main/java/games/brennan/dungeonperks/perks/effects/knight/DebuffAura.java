package games.brennan.dungeonperks.perks.effects.knight;

import games.brennan.dungeonperks.perks.BuiltPerks;
import games.brennan.dungeonperks.perks.aura.AuraCustomEffect;
import games.brennan.dungeonperks.perks.aura.AuraDef;
import games.brennan.dungeonperks.perks.aura.AuraLadder;
import games.brennan.dungeonperks.perks.aura.AuraTicker;
import games.brennan.dungeonperks.perks.aura.Auras;
import games.brennan.dungeonperks.perks.effects.warlock.BlindedMobs;
import games.brennan.dungeonperks.perks.effects.warlock.BossBarMobs;
import games.brennan.dungeonperks.perks.effects.warlock.WarlockPerks;
import games.brennan.playermob.entity.PlayerMobEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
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
 * and neutral mobs only while aggressive toward the Knight; bosses never. Pool: Weakness, Slowness,
 * Mining Fatigue, Harm, Blindness, Glowing; the Knight chooses which are on, up to as many as the ladder holds (Brennan, 2026-12-23; they
 * were drawn at random). Weakness lowers ranged hits as much as melee ({@link WeakenedRangedHits}).
 * Harm (Brennan, 2026-12-22) gives each mob whichever hurts it ({@link #harm}):
 * undead take vanilla Healing each second, others get Poison, mobs Poison cannot touch get Wither. Poison
 * and Wither stop at half a heart ({@link DebuffAuraEvents}); Healing does not. Lives from before Harm read
 * their Poison and Wither as Harm ({@link #ALIASES}). Blindness (Brennan, 2026-12-26) works on mobs as a thrown nether brick's does
 * ({@link BlindedMobs}): one only goes after what is close to it. Mining Fatigue
 * (Brennan, 2026-12-30) slows a mob's digging; Dungeon Train's digging mobs read it. Blindness and Glowing reach
 * {@link #FAR_BONUS} blocks further than the ladder says.</p>
 *
 * <p>Ladder ({@link #shape}): the first debuff enters at 2 blocks and grows to 3 (Brennan, 2026-12-22; was 1
 * growing to 4). After that each new debuff enters at 2 and gains a block a point until it matches the others, then one point adds a
 * block to all, then the next debuff enters. With all six owned, +1 to all alternates with a level
 * round. No cap.</p>
 */
public final class DebuffAura {

    public static final String ID = "debuff-aura";

    /** Poison, Wither or Healing, whichever hurts the mob. Not a registered effect: the aura applies it. */
    public static final ResourceLocation HARM = ResourceLocation.fromNamespaceAndPath("dungeontrain", "harm");

    public static final List<ResourceLocation> POOL = List.of(
        mc("weakness"), mc("slowness"), mc("mining_fatigue"), HARM, mc("blindness"), mc("glowing"));
    /** Lives from before Harm held Poison and Wither as their own debuffs: both read as Harm. */
    static final Map<ResourceLocation, ResourceLocation> ALIASES = Map.of(mc("poison"), HARM, mc("wither"), HARM);
    static final AuraCustomEffect HARM_EFFECT = new AuraCustomEffect(mc("poison"),
        "gui.dungeontrain.perks.aura.effect.harm", "gui.dungeontrain.perks.aura.effect.harm.desc", List.of(), DebuffAura::harm);
    static final AuraCustomEffect BLINDNESS_EFFECT = new AuraCustomEffect(mc("blindness"),
        "effect.minecraft.blindness", "gui.dungeontrain.perks.throws.tip.blind_mobs", List.of(WarlockPerks.BLIND_REACH),
        DebuffAura::blind);
    /** Plain Mining Fatigue: a custom effect only so its chip can say what it does to a mob. */
    static final AuraCustomEffect FATIGUE_EFFECT = new AuraCustomEffect(mc("mining_fatigue"),
        "effect.minecraft.mining_fatigue", "gui.dungeontrain.perks.aura.effect.mining_fatigue.desc", List.of(),
        (def, owner, target, amplifier) -> AuraTicker.give(def, target, MobEffects.DIG_SLOWDOWN, amplifier));
    /** Blocks Blindness and Glowing reach past the others: a blind mob still sees what is within 3 blocks. */
    static final int FAR_BONUS = 3;
    static final Map<ResourceLocation, Integer> RANGE_BONUS = Map.of(mc("blindness"), FAR_BONUS, mc("glowing"), FAR_BONUS);
    /** On before the player chooses. */
    static final ResourceLocation START = mc("weakness");
    /** Level rounds go round these. Blindness and Glowing are left out: a level changes nothing on them. */
    static final List<ResourceLocation> LEVEL_ORDER = List.of(mc("weakness"), mc("slowness"), HARM, mc("mining_fatigue"));

    static final int POOL_SIZE = POOL.size();
    /** Range a new debuff enters at. */
    static final int ENTERS_AT = 2;
    /** Range the first debuff grows to before the second enters. */
    static final int FIRST_GROWS_TO = 3;
    /** Seven seconds a copy, topped up in its last second: it fades about six seconds after a mob leaves. */
    static final int DURATION_TICKS = 140;
    static final int TOP_UP_TICKS = 20;

    public static final AuraLadder LADDER = DebuffAura::shape;

    private DebuffAura() {}

    /** Marks Debuff Aura built and registers its aura; its chips come from the aura, not stats. */
    static void declare() {
        BuiltPerks.markBuilt(ID);
        Auras.register(def());
    }

    public static AuraDef def() {
        return new AuraDef(ID, POOL, START, LEVEL_ORDER, LADDER, DURATION_TICKS, TOP_UP_TICKS,
            true, DebuffAura::isTarget, "debuff",
            Map.of(HARM, HARM_EFFECT, mc("blindness"), BLINDNESS_EFFECT, mc("mining_fatigue"), FATIGUE_EFFECT),
            ALIASES, RANGE_BONUS);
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

    /** Blindness on one target: a mob loses sight of what is not close to it, a player gets vanilla's. */
    static void blind(AuraDef def, LivingEntity owner, LivingEntity target, int amplifier) {
        if (target instanceof Mob mob && BossBarMobs.isBoss(mob)) return;
        AuraTicker.give(def, target, MobEffects.BLINDNESS, amplifier);
        if (target instanceof Mob mob && mob.level() instanceof ServerLevel level) BlindedMobs.blindWhileItLasts(level, mob);
    }

    /** The ranges (longest on first) and level rounds at {@code rank}, played forward point by point. */
    public static AuraLadder.Shape shape(int rank) {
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
                ranges.add(ENTERS_AT);
                lastWasAll = false;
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
