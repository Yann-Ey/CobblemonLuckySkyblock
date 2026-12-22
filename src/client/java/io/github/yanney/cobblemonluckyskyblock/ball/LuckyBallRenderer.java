package io.github.yanney.cobblemonluckyskyblock.ball;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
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
        // Rendu « entité » avec la lumière de la Ball elle-même : le rendu de bloc prendrait celle des blocs voisins,
        // et ses côtés deviendraient noirs dès qu'on construit autour.
        blocks.getModelRenderer().renderModel(pose.last(), buffers.getBuffer(RenderType.entityCutout(TextureAtlas.LOCATION_BLOCKS)),
                state, blocks.getBlockModel(state), 1F, 1F, 1F, light, overlay);
        pose.popPose();
    }
}
