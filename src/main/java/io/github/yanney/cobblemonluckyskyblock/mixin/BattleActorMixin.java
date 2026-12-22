package io.github.yanney.cobblemonluckyskyblock.mixin;

import com.cobblemon.mod.common.api.battles.model.actor.BattleActor;
import com.cobblemon.mod.common.battles.ShowdownActionResponse;
import io.github.yanney.cobblemonluckyskyblock.CobblemonLuckySkyblock;
import io.github.yanney.cobblemonluckyskyblock.trainer.TrainerMega;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** Laisse les dresseurs de la Ligue utiliser la Méga-Évolution (voir {@link TrainerMega}). */
@Mixin(value = BattleActor.class, remap = false)
public abstract class BattleActorMixin {
    @Inject(method = "setActionResponses", at = @At("HEAD"))
    private void cobblemonluckyskyblock$trainerMega(List<? extends ShowdownActionResponse> responses, CallbackInfo ci) {
        try {
            TrainerMega.onActionResponses((BattleActor) (Object) this, responses);
        } catch (RuntimeException e) {
            // Un combat sans Méga vaut mieux qu'un combat planté.
            CobblemonLuckySkyblock.LOGGER.error("Méga du dresseur : choix non modifié", e);
        }
    }
}
