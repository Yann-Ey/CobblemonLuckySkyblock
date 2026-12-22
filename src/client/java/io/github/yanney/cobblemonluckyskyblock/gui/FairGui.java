package io.github.yanney.cobblemonluckyskyblock.gui;

import io.github.yanney.cobblemonluckyskyblock.CobblemonLuckySkyblock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * Éléments de la direction artistique « fête foraine » (commune à tous les mods), repris de CobblemonShinyRace : planches de
 * bois de l'enseigne, mascotte, icônes, jauge et texte cerné. L'image est dessinée par {@code tools/assets/fairground.py}.
 * Les positions dans la planche sont celles du script.
 */
final class FairGui {
    private static final ResourceLocation SHEET = CobblemonLuckySkyblock.id("textures/gui/fairground.png");

    static final int INK = 0xFF180F0A;
    static final int CREAM = 0xFFFFF6E0;
    static final int YELLOW = 0xFFFFE27A;
    private static final int SHADOW = 0x5A000000;

    /** Une image de la planche. */
    enum Sprite {
        MASCOT(168, 0, 20, 28), BALL(192, 0, 17, 17), GREAT_BALL(192, 18, 17, 17), ULTRA_BALL(192, 36, 17, 17),
        MASTER_BALL(192, 54, 17, 17), SPARKLE(0, 64, 13, 13), STAR(16, 64, 9, 9),
        BOLT(32, 64, 7, 10);

        final int u, v, w, h;

        Sprite(int u, int v, int w, int h) {
            this.u = u;
            this.v = v;
            this.w = w;
            this.h = h;
        }
    }

    private FairGui() {}

    static void sprite(GuiGraphics g, Sprite s, int x, int y) {
        g.blit(SHEET, x, y, s.u, s.v, s.w, s.h);
    }

    static int shade(int color, float f) {
        int r = Math.min(255, (int) ((color >> 16 & 0xFF) * f));
        int gr = Math.min(255, (int) ((color >> 8 & 0xFF) * f));
        int b = Math.min(255, (int) ((color & 0xFF) * f));
        return 0xFF000000 | r << 16 | gr << 8 | b;
    }

    /** Planche clouée : bois clair ou sombre, contour d'encre aux coins rabotés, chant clair en haut et foncé en bas. */
    static void board(GuiGraphics g, int x, int y, int w, int h, boolean dark) {
        for (int dy = 0; dy < h; dy += 64) {
            for (int dx = 0; dx < w; dx += 64) {
                int tw = Math.min(64, w - dx), th = Math.min(64, h - dy);
                // Les coins restent vides, sinon ils dépassent du contour arrondi.
                if (dx == 0 && dy == 0) {
                    g.blit(SHEET, x + 1, y + 1, dark ? 65 : 1, 1, tw - 1, th - 1);
                } else {
                    int ox = dx == 0 ? 1 : 0, oy = dy == 0 ? 1 : 0;
                    g.blit(SHEET, x + dx + ox, y + dy + oy, (dark ? 64 : 0) + ox, oy, tw - ox, th - oy);
                }
            }
        }
        g.fill(x + 1, y, x + w - 1, y + 1, INK);
        g.fill(x + 1, y + h - 1, x + w - 1, y + h, INK);
        g.fill(x, y + 1, x + 1, y + h - 1, INK);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, INK);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, dark ? 0xFF7A5534 : 0xFF9A6C42);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, 0xFF3A2516);
    }

    static void shadow(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x + 2, y + 3, x + w + 2, y + h + 3, SHADOW);
    }

    static void chain(GuiGraphics g, int x, int y, int h) {
        for (int dy = 0; dy < h; dy += 15) g.blit(SHEET, x, y + dy, 28, 64, 3, Math.min(15, h - dy));
    }

    /** Texte cerné d'encre, lisible sur n'importe quel paysage sans cadre derrière. */
    static void text(GuiGraphics g, Font font, String s, int x, int y, int color) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) if (dx != 0 || dy != 0) g.drawString(font, s, x + dx, y + dy, INK, false);
        }
        g.drawString(font, s, x, y, color, false);
    }

    static void centered(GuiGraphics g, Font font, String s, int cx, int y, int color) {
        text(g, font, s, cx - font.width(s) / 2, y, color);
    }

    static PlayerSkin skin(String name) {
        var connection = Minecraft.getInstance().getConnection();
        PlayerInfo info = connection == null ? null : connection.getPlayerInfo(name);
        return info != null ? info.getSkin() : DefaultPlayerSkin.get(new UUID(0, name.hashCode()));
    }

    /** Retrait d'une ligne de rectangle aux coins ronds, en pixels. */
    static int inset(int row, int h, int radius) {
        int d = Math.max(radius - 1 - row, row - (h - radius));
        if (d <= 0) return 0;
        double r = radius - .5;
        return Math.max(0, (int) Math.ceil(radius - 1 - Math.sqrt(Math.max(0, r * r - d * d))));
    }

    static void round(GuiGraphics g, int x, int y, int w, int h, int radius, int color) {
        for (int row = 0; row < h; row++) {
            int in = inset(row, h, radius);
            g.fill(x + in, y + row, x + w - in, y + row + 1, color);
        }
    }

    /** Jauge en gélule ; {@code fill} et {@code ghost} (ce qui vient d'être perdu) vont de 0 à 1. */
    static void gauge(GuiGraphics g, int x, int y, int w, int h, float fill, float ghost, int light, int main, int dark) {
        round(g, x, y, w, h, h / 2 + 1, INK);
        int iw = w - 2, ih = h - 2, full = Math.round(iw * fill), lost = Math.round(iw * ghost);
        for (int row = 0; row < ih; row++) {
            int in = inset(row, ih, ih / 2 + 1), x0 = x + 1 + in, x1 = x + 1 + iw - in, ry = y + 1 + row;
            g.fill(x0, ry, x1, ry + 1, 0xFF3A2A30);
            int l = Math.min(x1, x + 1 + lost), e = Math.min(x1, x + 1 + full - (full > ih ? in : 0));
            if (l > x0) g.fill(x0, ry, l, ry + 1, 0xFFF4EAD0);
            if (e > x0) g.fill(x0, ry, e, ry + 1, row <= ih / 3 ? light : row == ih - 1 ? dark : main);
        }
    }

    /** Tête d'un joueur (8 pixels fois {@code scale}) cernée d'encre ; {@code x, y} est le coin du contour. */
    static void face(GuiGraphics g, String name, int x, int y, int scale) {
        PlayerSkin skin = skin(name);
        int size = 8 * scale;
        g.fill(x, y, x + size + 2, y + size + 2, INK);
        PlayerFaceRenderer.draw(g, skin, x + 1, y + 1, size);
    }
}
