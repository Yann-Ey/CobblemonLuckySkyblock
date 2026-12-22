package io.github.yanney.cobblemonluckyskyblock;

import io.github.yanney.cobblemonluckyskyblock.ball.LuckyBall;
import io.github.yanney.cobblemonluckyskyblock.ball.LuckyBallRenderer;
import io.github.yanney.cobblemonluckyskyblock.end.LeaguePortal;
import io.github.yanney.cobblemonluckyskyblock.gui.LuckyHud;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.blockentity.TheEndPortalRenderer;

/** Partie du mod qui ne tourne que chez le joueur : l'affichage. */
public final class CobblemonLuckySkyblockClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BattleKey.register();
        fixAddonTextures();
        BlockEntityRenderers.register(LuckyBall.BLOCK_ENTITY, LuckyBallRenderer::new);
        BlockEntityRenderers.register(LeaguePortal.BLOCK_ENTITY, TheEndPortalRenderer::new);
        LuckyHud.register();
    }

    /** Complete Cobblemon Collection 1.8.4 cherche les textures d'Arceus au mauvais endroit : il s'affichait en rose et noir. */
    private static void fixAddonTextures() {
        FabricLoader loader = FabricLoader.getInstance();
        if (!loader.isModLoaded("modccc")) return;
        loader.getModContainer(CobblemonLuckySkyblock.MOD_ID).ifPresent(mod -> ResourceManagerHelper.registerBuiltinResourcePack(
                CobblemonLuckySkyblock.id("ccc_textures"), mod, ResourcePackActivationType.ALWAYS_ENABLED));
    }
}
