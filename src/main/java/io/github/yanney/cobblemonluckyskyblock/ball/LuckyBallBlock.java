package io.github.yanney.cobblemonluckyskyblock.ball;

import com.mojang.serialization.MapCodec;
import io.github.yanney.cobblemonluckyskyblock.config.LuckyConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * La Poké Ball vivante : on la casse, elle reste en place et donne quelque chose.
 *
 * <p>La casse est interceptée par {@link LuckyBall}. Ici : l'apparence (une par palier) et la vitesse de casse.
 * La collision reste un cube plein, pour qu'on puisse se tenir dessus sans glisser.</p>
 */
public final class LuckyBallBlock extends BaseEntityBlock {
    /** Palier affiché : 1 Poké Ball, 2 Super Ball, 3 Hyper Ball, 4 Master Ball. */
    public static final IntegerProperty TIER = IntegerProperty.create("tier", 1, 4);
    private static final MapCodec<LuckyBallBlock> CODEC = simpleCodec(LuckyBallBlock::new);

    public LuckyBallBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(TIER, 1));
    }

    @Override
    protected MapCodec<LuckyBallBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(TIER);
    }

    /** Dessinée par notre moteur de rendu (elle bouge), pas avec les blocs immobiles du monde. */
    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    /** Même durée avec ou sans outil : c'est le rythme de la vidéo, réglé dans la config. */
    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return 1F / Math.max(1, LuckyConfig.get().ballBreakTicks);
    }

    /**
     * Le jeu du joueur enlève le bloc sans attendre le serveur : on le remet aussitôt, sinon la Ball clignote et
     * le joueur commence à tomber à chaque casse.
     */
    @Override
    public void destroy(LevelAccessor level, BlockPos pos, BlockState state) {
        if (level.isClientSide()) {
            level.setBlock(pos, state, Block.UPDATE_ALL_IMMEDIATE);
        }
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LuckyBallBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, LuckyBall.BLOCK_ENTITY, (world, pos, s, ball) -> ball.serverTick());
    }
}
