package io.github.yanney.cobblemonluckyskyblock.end;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.TheEndPortalBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Voile étoilé de l'anneau, debout. Un joueur qui le touche arrive au pied de la Tour de la Ligue. */
public final class LeaguePortalBlock extends BaseEntityBlock {
    private static final MapCodec<LeaguePortalBlock> CODEC = simpleCodec(LeaguePortalBlock::new);

    public LeaguePortalBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Veil(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE; // dessiné par le même effet que le portail de l'End
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (entity instanceof ServerPlayer player) {
            LeagueTower.enterPortal(player);
        }
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return ItemStack.EMPTY;
    }

    /** Réutilise l'effet étoilé de Minecraft, mais sur les deux faces tournées vers l'arène et vers le vide. */
    public static final class Veil extends TheEndPortalBlockEntity {
        public Veil(BlockPos pos, BlockState state) {
            super(LeaguePortal.BLOCK_ENTITY, pos, state);
        }

        @Override
        public boolean shouldRenderFace(Direction face) {
            return face.getAxis() == Direction.Axis.X;
        }
    }
}
