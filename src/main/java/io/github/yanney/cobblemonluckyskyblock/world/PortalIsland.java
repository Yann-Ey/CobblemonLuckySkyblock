package io.github.yanney.cobblemonluckyskyblock.world;

import io.github.yanney.cobblemonluckyskyblock.CobblemonLuckySkyblock;
import io.github.yanney.cobblemonluckyskyblock.config.LuckyConfig;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * L'île du portail de l'End : une ruine flottante loin de la Ball, avec les 12 cadres vides.
 *
 * <p>Sa direction dépend de la graine du monde. On la trouve en lançant un œil de l'Ender
 * ({@code mixin/EnderEyeItemMixin}) ; il faut un Pokémon volant ou un long pont pour l'atteindre.</p>
 */
public final class PortalIsland {
    private static final int RADIUS = 13;
    private static final int COLUMNS = 6;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private PortalIsland() {}

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(PortalIsland::placeIfNeeded);
    }

    /** @return le centre du portail (au niveau des cadres), ou {@code null} hors d'un Lucky Skyblock */
    public static BlockPos center(ServerLevel level) {
        return level.dimension() == Level.OVERWORLD ? state(level).center : null;
    }

    private static State state(ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(State.FACTORY, CobblemonLuckySkyblock.MOD_ID + "_portal_island");
    }

    private static void placeIfNeeded(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        if (!(overworld.getChunkSource().getGenerator() instanceof VoidChunkGenerator) || state(overworld).center != null) {
            return;
        }
        LuckyConfig config = LuckyConfig.get();
        double angle = RandomSource.create(overworld.getSeed()).nextDouble() * Math.PI * 2;
        BlockPos center = new BlockPos((int) Math.round(Math.cos(angle) * config.portalIslandDistance),
                config.portalIslandY, (int) Math.round(Math.sin(angle) * config.portalIslandDistance));
        build(overworld, center);
        state(overworld).center = center;
        state(overworld).setDirty();
        CobblemonLuckySkyblock.LOGGER.info("Île du portail posée en {}", center);
    }

    /** Construit l'île autour de {@code center}, qui est le milieu du portail. */
    public static void build(ServerLevel level, BlockPos center) {
        RandomSource random = RandomSource.create(487);
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > RADIUS + 0.4 - random.nextInt(2)) {
                    continue;
                }
                BlockPos floor = center.offset(x, -1, z);
                level.setBlock(floor, floor(random, d), FLAGS);
                int depth = 1 + (int) (12 * Math.pow(Math.max(0, 1 - d / RADIUS), 0.8)) + random.nextInt(3);
                for (int dy = 1; dy <= depth; dy++) {
                    level.setBlock(floor.below(dy), pick(random, Blocks.DEEPSLATE, Blocks.COBBLED_DEEPSLATE, Blocks.TUFF, Blocks.BLACKSTONE), FLAGS);
                }
            }
        }
        for (int i = 0; i < COLUMNS; i++) {
            double angle = Math.PI * 2 * (i + 0.5) / COLUMNS;
            column(level, center.offset((int) Math.round(Math.cos(angle) * 9), 0, (int) Math.round(Math.sin(angle) * 9)),
                    i % 3 == 2 ? 3 : 6 + random.nextInt(3), i % 3 == 2);
        }
        // Chaque cadre regarde vers le centre : sinon Minecraft n'allume pas le portail.
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockState frame = Blocks.END_PORTAL_FRAME.defaultBlockState().setValue(EndPortalFrameBlock.FACING, side.getOpposite());
            for (int i = -1; i <= 1; i++) {
                level.setBlock(center.relative(side, 2).relative(side.getClockWise(), i), frame, FLAGS);
            }
        }
    }

    private static BlockState floor(RandomSource random, double d) {
        if (d < 2.9) {
            return Blocks.CRYING_OBSIDIAN.defaultBlockState();
        }
        if (d >= 5 && d < 6) {
            return Blocks.GOLD_BLOCK.defaultBlockState();
        }
        return pick(random, Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_TILES, Blocks.CRACKED_DEEPSLATE_TILES, Blocks.MOSS_BLOCK, Blocks.POLISHED_DEEPSLATE);
    }

    private static void column(ServerLevel level, BlockPos base, int height, boolean broken) {
        level.setBlock(base, Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState(), FLAGS);
        for (int dy = 1; dy <= height; dy++) {
            level.setBlock(base.above(dy), Blocks.QUARTZ_PILLAR.defaultBlockState(), FLAGS);
        }
        if (!broken) {
            level.setBlock(base.above(height + 1), Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState(), FLAGS);
            level.setBlock(base.above(height + 2), Blocks.END_ROD.defaultBlockState(), FLAGS);
        }
    }

    private static BlockState pick(RandomSource random, Block... choices) {
        return choices[random.nextInt(choices.length)].defaultBlockState();
    }

    /** Sauvegardé avec le monde : où est l'île ({@code null} = pas encore posée). */
    static final class State extends SavedData {
        static final Factory<State> FACTORY = new Factory<>(State::new, State::load, null);

        BlockPos center;

        static State load(CompoundTag tag, HolderLookup.Provider registries) {
            State state = new State();
            state.center = tag.contains("center") ? BlockPos.of(tag.getLong("center")) : null;
            return state;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            if (center != null) {
                tag.putLong("center", center.asLong());
            }
            return tag;
        }
    }
}
