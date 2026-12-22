package io.github.yanney.cobblemonluckyskyblock.ball;

import io.github.yanney.cobblemonluckyskyblock.draw.Draw;
import io.github.yanney.cobblemonluckyskyblock.draw.Rewards;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Mémoire de la Ball : le tirage rare en attente pendant les trois secousses, et (côté client) le mouvement en cours.
 *
 * <p>Le tirage en attente est sauvegardé : quitter le jeu pendant le tremblement ne fait rien perdre.</p>
 */
public final class LuckyBallBlockEntity extends BlockEntity {
    /** Évènement de bloc envoyé aux clients ; le paramètre est le rang du {@link BallMotion.Kind}. */
    static final int EVENT_MOTION = 1;

    /** Le son des secousses d'une vraie capture (Cobblemon ne l'expose pas dans CobblemonSounds). */
    private static final SoundEvent SHAKE_SOUND =
            SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("cobblemon", "poke_ball.shake"));

    private Draw pending;
    private int shakeTicks;

    private BallMotion.Kind motion = BallMotion.Kind.IDLE;
    private long motionStart;

    public LuckyBallBlockEntity(BlockPos pos, BlockState state) {
        super(LuckyBall.BLOCK_ENTITY, pos, state);
    }

    /** Vrai pendant le tremblement : la Ball ne peut pas être cassée, le tirage est déjà joué. */
    public boolean isShaking() {
        return pending != null;
    }

    /** Lance les trois secousses ; la récompense sort à la fin. */
    void startShaking(Draw draw) {
        pending = draw;
        shakeTicks = 0;
        setChanged();
        playMotion(BallMotion.Kind.RARE);
    }

    void playMotion(BallMotion.Kind kind) {
        level.blockEvent(worldPosition, getBlockState().getBlock(), EVENT_MOTION, kind.ordinal());
    }

    void serverTick() {
        if (pending == null) {
            return;
        }
        ServerLevel world = (ServerLevel) level;
        double x = worldPosition.getX() + 0.5;
        double y = worldPosition.getY() + 1.1;
        double z = worldPosition.getZ() + 0.5;
        if (shakeTicks % BallMotion.SHAKE_TICKS == 0 && shakeTicks < BallMotion.RARE_TICKS) {
            world.playSound(null, worldPosition, SHAKE_SOUND, SoundSource.BLOCKS, 1F, 1F);
            world.sendParticles(ParticleTypes.CRIT, x, y, z, 12, 0.35, 0.1, 0.35, 0.1);
        }
        if (++shakeTicks >= BallMotion.RARE_TICKS) {
            Draw draw = pending;
            pending = null;
            setChanged();
            world.sendParticles(ParticleTypes.FIREWORK, x, y, z, 40, 0.3, 0.2, 0.3, 0.15);
            Rewards.give(world, worldPosition, draw);
        }
    }

    @Override
    public boolean triggerEvent(int id, int param) {
        if (id != EVENT_MOTION) {
            return super.triggerEvent(id, param);
        }
        motion = BallMotion.Kind.values()[param];
        motionStart = level.getGameTime();
        return true;
    }

    /** Inclinaison à dessiner (client). Une fois le mouvement fini, elle reprend son frémissement. */
    public float angle(float partialTick) {
        double elapsed = level.getGameTime() - motionStart + partialTick;
        if (motion != BallMotion.Kind.IDLE && elapsed < BallMotion.RARE_TICKS) {
            return BallMotion.angle(motion, elapsed);
        }
        return BallMotion.angle(BallMotion.Kind.IDLE, level.getGameTime() % 24000 + partialTick);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (pending != null) {
            tag.put("pending", pending.save());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        pending = tag.contains("pending") ? Draw.load(tag.getCompound("pending")) : null;
    }
}
