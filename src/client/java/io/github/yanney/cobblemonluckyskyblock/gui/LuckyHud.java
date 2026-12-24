package io.github.yanney.cobblemonluckyskyblock.gui;

import com.cobblemon.mod.common.client.CobblemonClient;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.yanney.cobblemonluckyskyblock.CobblemonLuckySkyblock;
import io.github.yanney.cobblemonluckyskyblock.gui.FairGui.Sprite;
import io.github.yanney.cobblemonluckyskyblock.show.HudPayload;
import io.github.yanney.cobblemonluckyskyblock.show.NoticePayload;
import io.github.yanney.cobblemonluckyskyblock.show.ScenePayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Ce qui s'affiche par-dessus le jeu, sans panneau : le compteur de casses en bas à droite, la barre de Giratina en haut
 * quand il est là, et les notifications à droite. La touche H cache tout.
 */
public final class LuckyHud {
    private static final KeyMapping KEY = new KeyMapping("key.cobblemonluckyskyblock.hud", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_H, "key.categories.cobblemonluckyskyblock");
    /** Ce fichier existe quand l'affichage est caché : le choix reste d'un lancement à l'autre. */
    private static final Path HIDDEN = FabricLoader.getInstance().getConfigDir().resolve("cobblemonluckyskyblock-affichage-cache");
    private static final Sprite[] BALLS = {Sprite.BALL, Sprite.GREAT_BALL, Sprite.ULTRA_BALL, Sprite.MASTER_BALL};
    /** Durée du petit saut de la Ball à chaque casse. */
    private static final long HOP_MS = 160;

    private static boolean visible = !Files.exists(HIDDEN);
    private static HudPayload hud = HudPayload.EMPTY;
    private static long brokenAt;
    /** Arrivée de la barre de boss (0 : pas de boss), dernière image, jauge affichée et trace de ce qui vient d'être perdu. */
    private static long bossSince, bossLast;
    private static float bossHealth, bossGhost;

    private LuckyHud() {}

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(HudPayload.TYPE, (payload, context) -> context.client().execute(() -> receive(payload)));
        ClientPlayNetworking.registerGlobalReceiver(ScenePayload.TYPE, (payload, context) -> context.client().execute(() -> {
                    Scenes.play(payload);
                    BrollMarks.scene(payload);
                }));
        ClientPlayNetworking.registerGlobalReceiver(NoticePayload.TYPE, (payload, context) -> context.client().execute(() -> {
                    Notices.add(payload);
                    BrollMarks.notice(payload);
                }));
        KeyBindingHelper.registerKeyBinding(KEY);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (KEY.consumeClick()) {
                toggle();
            }
        });
        HudRenderCallback.EVENT.register(LuckyHud::render);
        HudRenderCallback.EVENT.register(Scenes::render);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(LuckyHud::clear));
    }

    private static void receive(HudPayload payload) {
        if (payload.breaks() > hud.breaks()) {
            brokenAt = Util.getMillis();
        }
        hud = payload;
    }

    private static void clear() {
        hud = HudPayload.EMPTY;
        Scenes.clear();
        Notices.clear();
        PokeArt.clear();
    }

    private static void toggle() {
        visible = !visible;
        try {
            if (visible) {
                Files.deleteIfExists(HIDDEN);
            } else if (!Files.exists(HIDDEN)) {
                Files.createFile(HIDDEN);
            }
        } catch (IOException e) {
            CobblemonLuckySkyblock.LOGGER.warn("Choix d'affichage non enregistré", e);
        }
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        // En combat, l'interface de Cobblemon prend toute la place.
        if (mc.options.hideGui || mc.player == null || !visible || Scenes.playing() || CobblemonClient.INSTANCE.getBattle() != null) {
            return;
        }
        Notices.render(g, mc.font);
        renderBoss(g, mc.font);
        if (hud.tier() > 0) {
            renderCounter(g, mc.font);
        }
    }

    /** La Ball du palier et les casses : « 333/400 », ou « 812 » au dernier palier. */
    private static void renderCounter(GuiGraphics g, Font font) {
        String text = hud.next() > 0 ? hud.breaks() + "/" + hud.next() : String.valueOf(hud.breaks());
        int x = g.guiWidth() - 6 - font.width(text), y = g.guiHeight() - 21;
        int hop = Util.getMillis() - brokenAt < HOP_MS ? 2 : 0;
        FairGui.text(g, font, text, x, y + 5, FairGui.CREAM);
        FairGui.sprite(g, BALLS[Math.min(hud.tier(), BALLS.length) - 1], x - 21, y - hop);
    }

    /** Portrait rond, nom, niveau et jauge en gélule, en haut au centre ; elle descend quand le boss arrive. */
    private static void renderBoss(GuiGraphics g, Font font) {
        if (hud.boss().isEmpty()) {
            bossSince = 0;
            return;
        }
        HudPayload.Boss boss = hud.boss().get();
        long now = Util.getMillis();
        float health = boss.health() / 1000F;
        if (bossSince == 0) {
            bossSince = now;
            bossHealth = bossGhost = 0;
        }
        float t = (now - bossSince) / 1000F, step = Math.min(0.1F, (now - bossLast) / 1000F);
        bossLast = now;
        // La jauge se remplit à l'arrivée, puis suit les PV ; la partie perdue s'efface plus lentement.
        if (t > 0.3F) {
            bossHealth = Mth.approach(bossHealth, health, step * 1.6F);
        }
        bossGhost = Math.max(bossHealth, bossGhost - step * 0.35F);
        int x = g.guiWidth() / 2 - 84, y = Math.round(-44 + 50 * Scenes.overshoot(t / 0.42F));
        ScenePayload.Mon mon = boss.mon();
        FairGui.gauge(g, x + 30, y + 17, 138, 9, bossHealth, bossGhost, 0xFFD07AF0, 0xFF9A3FD0, 0xFF64208F);
        FairGui.round(g, x, y, 36, 36, 10, FairGui.INK);
        FairGui.round(g, x + 1, y + 1, 34, 34, 9, FairGui.CREAM);
        PokeArt.of(mon).head(g, x + 2, y + 2, 8);
        FairGui.text(g, font, mon.name().getString(), x + 40, y + 6, FairGui.CREAM);
        String level = String.valueOf(mon.level());
        FairGui.text(g, font, level, x + 166 - font.width(level), y + 6, FairGui.YELLOW);
    }
}
