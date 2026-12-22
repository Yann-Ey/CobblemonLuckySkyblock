package io.github.yanney.cobblemonluckyskyblock.draw;

import net.minecraft.nbt.CompoundTag;

/**
 * Le résultat d'un tirage.
 *
 * @param value identifiant de l'objet, de l'espèce ou de la surprise
 * @param count nombre d'objets (1 pour un Pokémon ou une surprise)
 * @param level niveau du Pokémon (0 sinon)
 * @param rare  vrai si la Ball doit trembler trois fois avant de le donner
 */
public record Draw(Kind kind, String value, int count, int level, boolean shiny, boolean rare) {
    /** Ce que la Ball peut donner. */
    public enum Kind { BLOCK, ITEM, POKEMON, SURPRISE }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("kind", kind.name());
        tag.putString("value", value);
        tag.putInt("count", count);
        tag.putInt("level", level);
        tag.putBoolean("shiny", shiny);
        tag.putBoolean("rare", rare);
        return tag;
    }

    public static Draw load(CompoundTag tag) {
        return new Draw(Kind.valueOf(tag.getString("kind")), tag.getString("value"), tag.getInt("count"),
                tag.getInt("level"), tag.getBoolean("shiny"), tag.getBoolean("rare"));
    }
}
