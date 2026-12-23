package games.brennan.dungeonperks.perks.echo;

import games.brennan.dungeonperks.perks.PerkRegistry;
import games.brennan.dungeonperks.perks.aura.AuraDraws;
import games.brennan.dungeonperks.perks.aura.AuraPicks;
import games.brennan.dungeonperks.perks.aura.AuraState;
import games.brennan.dungeonperks.perks.effects.knight.DebuffAura;
import games.brennan.dungeonperks.perks.effects.knight.KnightPerks;
import games.brennan.dungeonperks.perks.effects.lover.LoverAura;
import games.brennan.dungeonperks.perks.effects.tank.TankPerks;
import games.brennan.dungeonperks.perks.TierOnePerks;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The perks an echo carries, as saved in its data and as read back from another player's world. */
final class EchoPerksNbtTest {

    private static final String AURA = "aura";

    @BeforeAll
    static void boot() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        PerkRegistry.bootstrap();
    }

    private static EchoPerks roundTrip(EchoPerks perks) {
        CompoundTag data = new CompoundTag();
        EchoPerksNbt.write(data, perks);
        return EchoPerksNbt.read(data);
    }

    private static EchoPerks withAura(AuraDraws draws) {
        return new EchoPerks(Map.of(AURA, 10), AuraPicks.EMPTY, new AuraState.Draws(Map.of(AURA, draws)), AuraState.Toggles.empty());
    }

    private static CompoundTag ranks(Map<String, Integer> ranks) {
        CompoundTag saved = new CompoundTag();
        ranks.forEach(saved::putInt);
        CompoundTag tag = new CompoundTag();
        tag.put("ranks", saved);
        CompoundTag data = new CompoundTag();
        data.put(EchoPerksNbt.KEY, tag);
        return data;
    }

    @Test
    void everythingSurvivesARoundTrip() {
        ResourceLocation first = LoverAura.START;
        EchoPerks perks = new EchoPerks(
            Map.of(TierOnePerks.HEALTH, 7, TankPerks.TOTEM, 2, KnightPerks.CRITS, 12, AURA, 10),
            AuraPicks.EMPTY.with(AURA, List.of(LoverAura.POOL.get(4), first)),
            new AuraState.Draws(Map.of(AURA, new AuraDraws(List.of(first), List.of(-1)))),
            new AuraState.Toggles(Map.of(AURA, Set.of(first))));
        assertEquals(perks, roundTrip(perks));
    }

    @Test
    void noPerksWritesNothing() {
        CompoundTag data = new CompoundTag();
        EchoPerksNbt.write(data, EchoPerks.EMPTY);
        assertTrue(data.isEmpty());
        assertFalse(EchoPerksNbt.isIn(data));
        assertSame(EchoPerks.EMPTY, EchoPerksNbt.read(data));
    }

    @Test
    void unknownPerksAndPointlessRanksAreDropped() {
        EchoPerks read = EchoPerksNbt.read(ranks(Map.of("no_such_perk", 5, TierOnePerks.SPEED, 0,
            TierOnePerks.DAMAGE, -4, TierOnePerks.HEALTH, 3)));
        assertEquals(Map.of(TierOnePerks.HEALTH, 3), read.ranks());
    }

    @Test
    void ranksAreLimited() {
        EchoPerks read = EchoPerksNbt.read(ranks(Map.of(TierOnePerks.HEALTH, Integer.MAX_VALUE)));
        assertEquals(EchoPerksNbt.MAX_RANK, read.storedRank(TierOnePerks.HEALTH));
    }

    @Test
    void junkReadsAsNoPerks() {
        CompoundTag wrongType = new CompoundTag();
        wrongType.putString(EchoPerksNbt.KEY, "junk");
        assertTrue(EchoPerksNbt.read(wrongType).isEmpty());

        CompoundTag data = ranks(Map.of(TierOnePerks.HEALTH, 3));
        data.getCompound(EchoPerksNbt.KEY).put("aura_draws", StringTag.valueOf("junk"));
        data.getCompound(EchoPerksNbt.KEY).put("aura_off", StringTag.valueOf("junk"));
        EchoPerks read = EchoPerksNbt.read(data);
        assertEquals(3, read.storedRank(TierOnePerks.HEALTH));
        assertTrue(read.draws().isEmpty() && read.toggles().isEmpty());
    }

    @Test
    void aurasItCouldNeverHaveDrawnAreDropped() {
        ResourceLocation real = LoverAura.START;
        assertFalse(roundTrip(withAura(new AuraDraws(List.of(real), List.of()))).draws().isEmpty());
        for (AuraDraws bad : List.of(
                new AuraDraws(List.of(ResourceLocation.withDefaultNamespace("instant_damage")), List.of()),
                new AuraDraws(List.of(real, real), List.of()),
                new AuraDraws(List.of(real), List.of(1)),
                new AuraDraws(List.of(real), java.util.Collections.nCopies(EchoPerksNbt.MAX_RANK + 1, -1)))) {
            EchoPerks read = roundTrip(withAura(bad));
            assertTrue(read.draws().isEmpty(), bad.toString());
            assertEquals(10, read.storedRank(AURA));
        }
    }

    @Test
    void picksAnAuraHasNotGotAreDropped() {
        AuraPicks picks = AuraPicks.EMPTY.with("health", List.of(LoverAura.START))
            .with(AURA, List.of(ResourceLocation.withDefaultNamespace("instant_damage"), LoverAura.START, LoverAura.START));
        EchoPerks read = roundTrip(new EchoPerks(Map.of(AURA, 10), picks));
        assertEquals(AuraPicks.EMPTY.with(AURA, List.of(LoverAura.START)), read.picks());
    }

    @Test
    void anEchoFromBeforeHarmKeepsIt() {
        AuraDraws old = new AuraDraws(List.of(ResourceLocation.withDefaultNamespace("wither")), List.of());
        EchoPerks read = roundTrip(new EchoPerks(Map.of("debuff-aura", 3), AuraPicks.EMPTY,
            new AuraState.Draws(Map.of("debuff-aura", old)), AuraState.Toggles.empty()));
        assertEquals(List.of(DebuffAura.HARM), read.picks().of(DebuffAura.def(), read.draws(), read.toggles()));
    }
}
