package io.github.yanney.cobblemonluckyskyblock.mixin;

import com.mojang.serialization.Lifecycle;
import io.github.yanney.cobblemonluckyskyblock.config.LuckyConfig;
import net.minecraft.world.level.storage.PrimaryLevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Pas d'avertissement « expérimental » à chaque réouverture du monde (voir WorldOpenFlowsMixin). */
@Mixin(PrimaryLevelData.class)
public class PrimaryLevelDataMixin {
    @Inject(method = "worldGenSettingsLifecycle", at = @At("HEAD"), cancellable = true)
    private void cobblemonluckyskyblock$stableLifecycle(CallbackInfoReturnable<Lifecycle> cir) {
        if (LuckyConfig.get().hideExperimentalWarning) {
            cir.setReturnValue(Lifecycle.stable());
        }
    }
}
