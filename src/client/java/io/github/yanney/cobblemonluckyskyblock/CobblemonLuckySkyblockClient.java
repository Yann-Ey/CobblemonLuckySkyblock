package io.github.yanney.cobblemonluckyskyblock;

import io.github.yanney.cobblemonluckyskyblock.ball.LuckyBall;
import io.github.yanney.cobblemonluckyskyblock.ball.LuckyBallRenderer;
import io.github.yanney.cobblemonluckyskyblock.end.LeaguePortal;
import io.github.yanney.cobblemonluckyskyblock.gui.LuckyHud;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.blockentity.TheEndPortalRenderer;

/** Partie du mod qui ne tourne que chez le joueur : l'affichage. */
public final class CobblemonLuckySkyblockClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BattleKey.register();
        BlockEntityRenderers.register(LuckyBall.BLOCK_ENTITY, LuckyBallRenderer::new);
        BlockEntityRenderers.register(LeaguePortal.BLOCK_ENTITY, TheEndPortalRenderer::new);
        LuckyHud.register();
    }
}
