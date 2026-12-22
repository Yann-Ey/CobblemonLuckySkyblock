package io.github.yanney.cobblemonluckyskyblock.mixin;

import com.cobblemon.mod.common.api.battles.model.actor.AIBattleActor;
import com.cobblemon.mod.common.api.battles.model.ai.BattleAI;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Change l'IA d'un combattant : Cobblemon fait jouer tous les Pokémon sauvages au hasard, Giratina compris. */
@Mixin(value = AIBattleActor.class, remap = false)
public interface AIBattleActorAccessor {
    @Mutable
    @Accessor("battleAI")
    void cobblemonluckyskyblock$setBattleAI(BattleAI ai);
}
