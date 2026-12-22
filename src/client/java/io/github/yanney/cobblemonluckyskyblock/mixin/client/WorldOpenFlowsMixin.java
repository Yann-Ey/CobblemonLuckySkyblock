package io.github.yanney.cobblemonluckyskyblock.mixin.client;

import com.mojang.serialization.Lifecycle;
import io.github.yanney.cobblemonluckyskyblock.config.LuckyConfig;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Pas d'écran « Paramètres expérimentaux » à la création d'un monde Lucky Skyblock (le
 * générateur vide vient d'un pack de données, que Minecraft classe toujours « expérimental »).
 * Désactivable avec {@code hideExperimentalWarning=false}.
 */
@Mixin(WorldOpenFlows.class)
public class WorldOpenFlowsMixin {
    @ModifyVariable(method = "confirmWorldCreation", at = @At("HEAD"), argsOnly = true)
    private static Lifecycle cobblemonluckyskyblock$stableLifecycle(Lifecycle lifecycle) {
        return LuckyConfig.get().hideExperimentalWarning ? Lifecycle.stable() : lifecycle;
    }
}
