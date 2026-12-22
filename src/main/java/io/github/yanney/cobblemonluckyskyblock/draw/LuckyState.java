package io.github.yanney.cobblemonluckyskyblock.draw;

import io.github.yanney.cobblemonluckyskyblock.CobblemonLuckySkyblock;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;

/** Avancement de la partie, sauvegardé avec le monde : nombre de casses et total de ce qui est déjà sorti. */
public final class LuckyState extends SavedData {
    private static final SavedData.Factory<LuckyState> FACTORY =
            new SavedData.Factory<>(LuckyState::new, LuckyState::load, null);

    private int breaks;
    private final Map<String, Integer> given = new HashMap<>();

    /** Un seul état par partie, rangé dans l'Overworld quelle que soit la dimension demandée. */
    public static LuckyState get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, CobblemonLuckySkyblock.MOD_ID + "_state");
    }

    public int breaks() {
        return breaks;
    }

    public void addBreak() {
        setBreaks(breaks + 1);
    }

    public void setBreaks(int breaks) {
        this.breaks = breaks;
        setDirty();
    }

    /** Combien d'exemplaires sont déjà sortis de la Ball (sert à l'anti-blocage). */
    public int given(String value) {
        return given.getOrDefault(value, 0);
    }

    public void addGiven(String value, int count) {
        given.merge(value, count, Integer::sum);
        setDirty();
    }

    static LuckyState load(CompoundTag tag, HolderLookup.Provider registries) {
        LuckyState state = new LuckyState();
        state.breaks = tag.getInt("breaks");
        CompoundTag items = tag.getCompound("given");
        items.getAllKeys().forEach(key -> state.given.put(key, items.getInt(key)));
        return state;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("breaks", breaks);
        CompoundTag items = new CompoundTag();
        given.forEach(items::putInt);
        tag.put("given", items);
        return tag;
    }
}
