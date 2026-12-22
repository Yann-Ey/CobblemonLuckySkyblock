package io.github.yanney.cobblemonluckyskyblock.ball;

import com.cobblemon.mod.common.CobblemonSounds;
import io.github.yanney.cobblemonluckyskyblock.CobblemonLuckySkyblock;
import io.github.yanney.cobblemonluckyskyblock.config.LuckyConfig;
import io.github.yanney.cobblemonluckyskyblock.draw.Draw;
import io.github.yanney.cobblemonluckyskyblock.draw.LuckyDraws;
import io.github.yanney.cobblemonluckyskyblock.draw.LuckyState;
import io.github.yanney.cobblemonluckyskyblock.draw.Rewards;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** Enregistre la Poké Ball vivante et décide de ce qui se passe à chaque casse. */
public final class LuckyBall {
    public static final LuckyBallBlock BLOCK = new LuckyBallBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_RED).strength(1F, 3_600_000F).sound(SoundType.METAL).noOcclusion().noLootTable()
            .pushReaction(PushReaction.BLOCK).isValidSpawn((state, level, pos, type) -> false));

    public static final BlockEntityType<LuckyBallBlockEntity> BLOCK_ENTITY =
            BlockEntityType.Builder.of(LuckyBallBlockEntity::new, BLOCK).build(null);

    private LuckyBall() {}

    public static void register() {
        Registry.register(BuiltInRegistries.BLOCK, CobblemonLuckySkyblock.id("lucky_ball"), BLOCK);
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, CobblemonLuckySkyblock.id("lucky_ball"), BLOCK_ENTITY);
        // Renvoyer false annule la casse : la Ball est indestructible, elle donne seulement son tirage.
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
            if (!state.is(BLOCK)) {
                return true;
            }
            if (level instanceof ServerLevel world && player instanceof ServerPlayer serverPlayer
                    && blockEntity instanceof LuckyBallBlockEntity ball) {
                onBreak(world, pos, ball, serverPlayer);
            }
            return false;
        });
    }

    /** Une casse : le compteur avance, le palier peut changer, puis un tirage sort (tout de suite, ou après le tremblement). */
    static void onBreak(ServerLevel world, BlockPos pos, LuckyBallBlockEntity ball, ServerPlayer player) {
        if (ball.isShaking()) {
            return;
        }
        LuckyState state = LuckyState.get(world);
        state.addBreak();
        int tier = LuckyConfig.get().tierIndex(state.breaks()) + 1;
        if (world.getBlockState(pos).getValue(LuckyBallBlock.TIER) != tier) {
            showTier(world, pos, tier, player);
        }
        Draw draw = LuckyDraws.next(world, state);
        release(world, pos, draw);
        player.displayClientMessage(progress(state.breaks(), tier), true);
    }

    /**
     * Fait sortir un tirage : tout de suite, ou après les trois secousses s'il est rare.
     *
     * @return faux si la Ball n'est pas là ou tremble déjà
     */
    public static boolean release(ServerLevel world, BlockPos pos, Draw draw) {
        if (!(world.getBlockEntity(pos) instanceof LuckyBallBlockEntity ball) || ball.isShaking()) {
            return false;
        }
        if (draw.rare()) {
            ball.startShaking(draw);
        } else {
            ball.playMotion(BallMotion.Kind.HIT);
            Rewards.give(world, pos, draw);
        }
        return true;
    }

    /** Change l'apparence de la Ball et l'annonce en grand. */
    public static void showTier(ServerLevel world, BlockPos pos, int tier, ServerPlayer player) {
        world.setBlock(pos, world.getBlockState(pos).setValue(LuckyBallBlock.TIER, tier), Block.UPDATE_ALL);
        world.playSound(null, pos, CobblemonSounds.EVOLUTION_NOTIFICATION, SoundSource.BLOCKS, 1F, 1F);
        world.playSound(null, pos, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.BLOCKS, 1F, 1F);
        world.sendParticles(ParticleTypes.FIREWORK, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 80, 0.5, 0.4, 0.5, 0.2);
        player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("ball.cobblemonluckyskyblock.evolves")));
        player.connection.send(new ClientboundSetTitleTextPacket(tierName(tier)));
    }

    private static Component progress(int breaks, int tier) {
        return tier < LuckyConfig.get().tiers.size()
                ? Component.translatable("ball.cobblemonluckyskyblock.progress", tierName(tier), breaks, LuckyConfig.get().tiers.get(tier).fromBreak)
                : Component.translatable("ball.cobblemonluckyskyblock.progress_last", tierName(tier), breaks);
    }

    private static Component tierName(int tier) {
        return Component.translatable("ball.cobblemonluckyskyblock.tier." + tier);
    }
}
