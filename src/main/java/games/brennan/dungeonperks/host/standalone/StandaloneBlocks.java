package games.brennan.dungeonperks.host.standalone;

import games.brennan.dungeonperks.perks.PerksMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The two blocks cosmic apples place, for worlds with no host. A host (Dungeon Train) registers its own,
 * drawn with its sky renderer; these are plain models with the same ids, so a save moves between them.
 */
public final class StandaloneBlocks {

    /** Glass's hardness: both break as quickly as a glass pane, by hand or any tool, for nothing. */
    private static final float GLASS_HARDNESS = 0.3F;

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(PerksMod.NAMESPACE);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
        DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, PerksMod.NAMESPACE);

    public static final DeferredBlock<StandaloneEngineStarBlock> ENGINE_STAR = BLOCKS.register("engine_star",
        () -> new StandaloneEngineStarBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_PURPLE)
            .strength(GLASS_HARDNESS)
            .noCollission()
            .noOcclusion()
            .noLootTable()
            .lightLevel(state -> 7)
            .isValidSpawn((state, level, pos, type) -> false)
            .pushReaction(PushReaction.BLOCK)
            .sound(SoundType.GLASS)));

    public static final DeferredBlock<StandaloneConstellationWindowBlock> CONSTELLATION_WINDOW =
        BLOCKS.register("constellation_window", () -> new StandaloneConstellationWindowBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_BLUE)
            .strength(GLASS_HARDNESS)
            .noCollission()
            .noOcclusion()
            .noLootTable()
            .isValidSpawn((state, level, pos, type) -> false)
            .isSuffocating((state, level, pos) -> false)
            .isViewBlocking((state, level, pos) -> false)
            .isRedstoneConductor((state, level, pos) -> false)
            .pushReaction(PushReaction.BLOCK)
            .sound(SoundType.GLASS)));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StandaloneEngineStarBlockEntity>> ENGINE_STAR_ENTITY =
        BLOCK_ENTITIES.register("engine_star", () -> BlockEntityType.Builder
            .of(StandaloneEngineStarBlockEntity::new, ENGINE_STAR.get())
            .build(null));

    private StandaloneBlocks() {}

    /** Only with no host: a host registers these ids itself. */
    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
    }
}
