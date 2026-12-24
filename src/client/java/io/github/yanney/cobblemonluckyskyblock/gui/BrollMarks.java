package io.github.yanney.cobblemonluckyskyblock.gui;

import io.github.yanney.cobblemonluckyskyblock.show.NoticePayload;
import io.github.yanney.cobblemonluckyskyblock.show.ScenePayload;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

import java.util.function.BiConsumer;

/** Annonce les grands moments de la partie au mod B-roll, qui les marque pour le montage. Sans lui, il ne se passe rien. */
final class BrollMarks {
    private BrollMarks() {}

    /** L'arrivée de Giratina n'y est pas : le B-roll marque déjà chaque légendaire. */
    static void scene(ScenePayload scene) {
        switch (scene.kind()) {
            // « Super Ball » ne dit pas ce qui arrive : « La Ball évolue ! », si.
            case ScenePayload.SIGN -> mark(key(scene.title()).startsWith("ball.")
                    ? scene.subtitle().getString() + " " + scene.title().getString() : scene.title().getString(), true);
            case ScenePayload.HALL -> mark(scene.title(), true);
            case ScenePayload.VERSUS -> mark(Component.translatable("broll.cobblemonluckyskyblock.versus",
                    scene.sides().get(0).name(), scene.sides().get(1).name()), false);
            default -> {}
        }
    }

    /** Ce que la Ball vient de donner de rare, et ses surprises. Un shiny a déjà son repère. */
    static void notice(NoticePayload notice) {
        String key = key(notice.text());
        if (notice.icon() == NoticePayload.ITEM) {
            mark(Component.translatable("broll.cobblemonluckyskyblock.item", notice.text()), false);
        } else if (key.startsWith("surprise.") || key.equals("ball.cobblemonluckyskyblock.rare_pokemon")) {
            mark(notice.text(), false);
        }
    }

    private static String key(Component text) {
        return text.getContents() instanceof TranslatableContents t ? t.getKey() : "";
    }

    private static void mark(Component name, boolean big) {
        mark(name.getString(), big);
    }

    @SuppressWarnings("unchecked")
    private static void mark(String name, boolean big) {
        if (FabricLoader.getInstance().getObjectShare().get("brollstudio:moment") instanceof BiConsumer<?, ?> moment) {
            ((BiConsumer<String, Boolean>) moment).accept(name, big);
        }
    }
}
