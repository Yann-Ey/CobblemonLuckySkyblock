package io.github.yanney.cobblemonluckyskyblock.trainer;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.npc.NPCClass;
import com.cobblemon.mod.common.api.npc.NPCClasses;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.api.storage.party.NPCPartyStore;
import com.cobblemon.mod.common.battles.BattleBuilder;
import com.cobblemon.mod.common.battles.BattleFormat;
import com.cobblemon.mod.common.battles.BattleStartResult;
import com.cobblemon.mod.common.entity.npc.NPCEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import io.github.yanney.cobblemonluckyskyblock.CobblemonLuckySkyblock;
import io.github.yanney.cobblemonluckyskyblock.config.LuckyConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Fait apparaître les dresseurs de la Ligue (PNJ de Cobblemon) et lance leurs combats. */
public final class TrainerBattles {
    /** Étiquette posée sur nos dresseurs : seuls eux méga-évoluent grâce à {@link TrainerMega}. */
    public static final String TAG = CobblemonLuckySkyblock.MOD_ID + ".trainer";
    private static final int MAX_LEVEL = 100;

    private TrainerBattles() {}

    /**
     * Crée un dresseur avec son équipe complète, sans lancer de combat.
     *
     * @param level niveau de tous ses Pokémon
     * @return le PNJ, ou {@code null} si sa définition est introuvable ou si le monde a refusé l'entité
     */
    public static NPCEntity spawn(ServerLevel world, Vec3 pos, float yaw, LuckyConfig.Trainer trainer, int level) {
        NPCClass npcClass = NPCClasses.getByIdentifier(CobblemonLuckySkyblock.id("trainer"));
        if (npcClass == null) {
            CobblemonLuckySkyblock.LOGGER.error("Définition du dresseur absente (data/.../npcs/trainer.json)");
            return null;
        }
        NPCEntity npc = new NPCEntity(world);
        npc.setNpc(npcClass);
        npc.moveTo(pos.x, pos.y, pos.z, yaw, 0F);
        npc.setYHeadRot(yaw);
        npc.initialize(level);
        npc.setSkill(trainer.skill);
        npc.setCustomName(Component.literal(trainer.name));
        npc.addTag(TAG);
        npc.setPersistenceRequired();
        NPCPartyStore party = new NPCPartyStore(npc);
        for (String line : trainer.team) {
            party.add(createPokemon(line, level));
        }
        npc.setParty(party);
        return world.addFreshEntity(npc) ? npc : null;
    }

    /** Lance le combat 1 contre 1. L'équipe du dresseur est soignée, pas celle du joueur. */
    public static BattleStartResult challenge(ServerPlayer player, NPCEntity npc) {
        if (npc.getParty() != null) {
            npc.getParty().heal();
        }
        return BattleBuilder.INSTANCE.pvn(player, npc, null, BattleFormat.Companion.getGEN_9_SINGLES(),
                false, false, Cobblemon.INSTANCE.getStorage().getParty(player));
    }

    /** Niveau des Pokémon du dresseur : moyenne de l'équipe du joueur + écart du dresseur, entre 1 et 100. */
    public static int levelFor(ServerPlayer player, LuckyConfig.Trainer trainer) {
        return levelFor(player, trainer.levelOffset);
    }

    /** Moyenne de l'équipe du joueur + un écart, entre 1 et 100. */
    public static int levelFor(ServerPlayer player, int offset) {
        int sum = 0;
        int count = 0;
        for (Pokemon pokemon : Cobblemon.INSTANCE.getStorage().getParty(player)) {
            sum += pokemon.getLevel();
            count++;
        }
        return scaledLevel(sum, count, offset);
    }

    /** Calcul pur de {@link #levelFor}, séparé pour les tests unitaires. */
    static int scaledLevel(int levelSum, int count, int offset) {
        int average = count == 0 ? 1 : Math.round((float) levelSum / count);
        return Math.max(1, Math.min(MAX_LEVEL, average + offset));
    }

    /** Crée un Pokémon de dresseur à partir d'une ligne de la config. */
    public static Pokemon createPokemon(String line, int level) {
        PokemonProperties properties = PokemonProperties.Companion.parse(line);
        properties.setLevel(level);
        return properties.create();
    }
}
