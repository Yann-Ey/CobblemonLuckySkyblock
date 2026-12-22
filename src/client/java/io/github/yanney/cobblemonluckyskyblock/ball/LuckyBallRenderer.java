package io.github.yanney.cobblemonluckyskyblock.ball;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

/** Dessine la Poké Ball vivante, inclinée autour de sa base selon {@link BallMotion}. */
public final class LuckyBallRenderer implements BlockEntityRenderer<LuckyBallBlockEntity> {
    private final BlockRenderDispatcher blocks;

    public LuckyBallRenderer(BlockEntityRendererProvider.Context context) {
        this.blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(LuckyBallBlockEntity ball, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = ball.getBlockState();
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.ZP.rotationDegrees(ball.angle(partialTick)));
        pose.translate(-0.5, 0, -0.5);
        // « cutout » sans mipmap : les cases de la texture ne bavent pas les unes sur les autres de loin.
        blocks.getModelRenderer().tesselateBlock(ball.getLevel(), blocks.getBlockModel(state), state, ball.getBlockPos(), pose,
                buffers.getBuffer(RenderType.cutout()), false, RandomSource.create(), state.getSeed(ball.getBlockPos()), overlay);
        pose.popPose();
    }
}
