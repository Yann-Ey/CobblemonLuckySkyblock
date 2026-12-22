package io.github.yanney.cobblemonluckyskyblock.trainer;

import com.cobblemon.mod.common.api.battles.model.actor.BattleActor;
import com.cobblemon.mod.common.battles.MoveActionResponse;
import com.cobblemon.mod.common.battles.ShowdownActionResponse;
import com.cobblemon.mod.common.battles.ShowdownMoveset;
import com.cobblemon.mod.common.entity.npc.NPCBattleActor;
import io.github.yanney.cobblemonluckyskyblock.CobblemonLuckySkyblock;

import java.util.List;

/**
 * Méga-Évolution des dresseurs : l'IA de Cobblemon ne la choisit jamais.
 *
 * <p>Dès qu'un Pokémon du dresseur attaque et que Showdown (le moteur de combat) l'autorise à méga-évoluer
 * (bonne gemme tenue, une seule Méga par combat), on ajoute « mega » à son choix. C'est Showdown qui le
 * transforme : les stats, le type et le talent changent vraiment, pas seulement le modèle.</p>
 */
public final class TrainerMega {
    private TrainerMega() {}

    /** Appelé (mixin) quand un camp envoie ses choix à Showdown. */
    public static void onActionResponses(BattleActor actor, List<? extends ShowdownActionResponse> responses) {
        if (!(actor instanceof NPCBattleActor npcActor) || !npcActor.getNpc().getTags().contains(TrainerBattles.TAG)
                || actor.getRequest() == null) {
            return;
        }
        List<ShowdownMoveset> active = actor.getRequest().getActive();
        if (active == null) {
            return; // changement de Pokémon forcé : pas d'attaque ce tour-ci
        }
        for (int i = 0; i < responses.size() && i < active.size(); i++) {
            if (responses.get(i) instanceof MoveActionResponse move && move.getGimmickID() == null
                    && active.get(i).getCanMegaEvo()) {
                move.setGimmickID("mega");
                CobblemonLuckySkyblock.LOGGER.info("{} méga-évolue", npcActor.getNpc().getName().getString());
                return;
            }
        }
    }
}
