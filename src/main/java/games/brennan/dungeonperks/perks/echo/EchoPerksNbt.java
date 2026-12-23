package games.brennan.dungeonperks.perks.echo;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import games.brennan.dungeonperks.perks.PerkRegistry;
import games.brennan.dungeonperks.perks.PerksMod;
import games.brennan.dungeonperks.perks.aura.AuraDef;
import games.brennan.dungeonperks.perks.aura.AuraDraws;
import games.brennan.dungeonperks.perks.aura.AuraPicks;
import games.brennan.dungeonperks.perks.aura.AuraState;
import games.brennan.dungeonperks.perks.aura.Auras;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * {@link EchoPerks} to and from an echo's NBT, under one key. A life can come from another player's
 * world, so reading trusts nothing: only known perks, ranks held to {@link #MAX_RANK}, and only effects
 * the aura really has. Anything unreadable is dropped, never thrown.
 */
public final class EchoPerksNbt {

    /** The key in the echo's saved data (and so in the life PlayerMob stores and sends). */
    public static final String KEY = PerksMod.NAMESPACE + ":perks";
    /** Far past any real run; stops a tampered life making an echo nothing can kill. */
    public static final int MAX_RANK = 100;

    private static final String RANKS = "ranks";
    private static final String PICKS = "aura_picks";
    private static final String DRAWS = "aura_draws";
    private static final String TOGGLES = "aura_off";
    private static final Logger LOGGER = LogUtils.getLogger();

    private EchoPerksNbt() {}

    /** Writes {@code perks} into {@code data}; an empty record writes nothing. */
    public static void write(CompoundTag data, EchoPerks perks) {
        if (perks.isEmpty()) return;
        CompoundTag tag = new CompoundTag();
        CompoundTag ranks = new CompoundTag();
        perks.ranks().forEach(ranks::putInt);
        tag.put(RANKS, ranks);
        if (!perks.picks().isEmpty()) put(tag, PICKS, AuraPicks.CODEC, perks.picks());
        if (!perks.draws().isEmpty()) put(tag, DRAWS, AuraState.Draws.CODEC, perks.draws());
        if (!perks.toggles().isEmpty()) put(tag, TOGGLES, AuraState.Toggles.CODEC, perks.toggles());
        data.put(KEY, tag);
    }

    private static <T> void put(CompoundTag tag, String key, Codec<T> codec, T value) {
        codec.encodeStart(NbtOps.INSTANCE, value)
            .resultOrPartial(e -> LOGGER.warn("[DungeonTrain] echo perks: could not save {}: {}", key, e))
            .ifPresent(t -> tag.put(key, t));
    }

    public static boolean isIn(CompoundTag data) {
        return data.contains(KEY, Tag.TAG_COMPOUND);
    }

    public static EchoPerks read(CompoundTag data) {
        if (!isIn(data)) return EchoPerks.EMPTY;
        PerkRegistry.bootstrap();
        CompoundTag tag = data.getCompound(KEY);
        Map<String, Integer> ranks = new HashMap<>();
        CompoundTag saved = tag.getCompound(RANKS);
        for (String id : saved.getAllKeys()) {
            int rank = Math.min(MAX_RANK, saved.getInt(id));
            if (rank > 0 && PerkRegistry.isKnown(id)) ranks.put(id, rank);
        }
        if (ranks.isEmpty()) return EchoPerks.EMPTY;
        return new EchoPerks(ranks, picks(get(tag, PICKS, AuraPicks.CODEC, AuraPicks.EMPTY)),
            draws(get(tag, DRAWS, AuraState.Draws.CODEC, AuraState.Draws.empty())),
            get(tag, TOGGLES, AuraState.Toggles.CODEC, AuraState.Toggles.empty()));
    }

    private static <T> T get(CompoundTag tag, String key, Codec<T> codec, T fallback) {
        Tag saved = tag.get(key);
        if (saved == null) return fallback;
        return codec.parse(NbtOps.INSTANCE, saved)
            .resultOrPartial(e -> LOGGER.warn("[DungeonTrain] echo perks: ignored unreadable {}: {}", key, e))
            .orElse(fallback);
    }

    /** Known auras only; {@link AuraPicks#of} drops effects the aura hasn't got when they are read. */
    private static AuraPicks picks(AuraPicks saved) {
        Map<String, List<ResourceLocation>> kept = new HashMap<>();
        saved.byAura().forEach((auraId, picks) -> {
            AuraDef def = Auras.of(auraId);
            if (def != null) kept.put(auraId, saved.of(def, AuraState.Draws.empty(), AuraState.Toggles.empty()));
        });
        return new AuraPicks(kept);
    }

    private static AuraState.Draws draws(AuraState.Draws saved) {
        Map<String, AuraDraws> kept = new HashMap<>();
        saved.byAura().forEach((auraId, draws) -> {
            AuraDef def = Auras.of(auraId);
            if (def == null) return;
            AuraDraws now = draws.normalized(def.aliases());
            if (isReal(def, now)) kept.put(auraId, now);
        });
        return new AuraState.Draws(kept);
    }

    /** Could {@code def} have drawn this? Anything else is dropped whole, leaving the aura its starting effect. */
    private static boolean isReal(AuraDef def, AuraDraws draws) {
        List<ResourceLocation> effects = draws.effects();
        return def.pool().containsAll(effects)
            && effects.stream().distinct().count() == effects.size()
            && draws.levelUps().size() <= MAX_RANK
            && draws.levelUps().stream().allMatch(i -> i == -1
                || i >= 0 && i < effects.size() && def.levelOrder().contains(effects.get(i)));
    }
}
