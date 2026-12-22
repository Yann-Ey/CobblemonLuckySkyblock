package io.github.yanney.cobblemonluckyskyblock;

import io.github.yanney.cobblemonluckyskyblock.ball.LuckyBall;
import io.github.yanney.cobblemonluckyskyblock.ball.LuckyBallRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

/** Partie du mod qui ne tourne que chez le joueur : l'affichage. */
public final class CobblemonLuckySkyblockClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BlockEntityRenderers.register(LuckyBall.BLOCK_ENTITY, LuckyBallRenderer::new);
    }
}
