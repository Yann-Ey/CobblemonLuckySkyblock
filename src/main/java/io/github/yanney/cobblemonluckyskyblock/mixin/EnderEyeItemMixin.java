package io.github.yanney.cobblemonluckyskyblock.mixin;

import io.github.yanney.cobblemonluckyskyblock.world.PortalIsland;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.EnderEyeItem;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Dans un Lucky Skyblock il n'y a pas de fort : l'œil de l'Ender vole vers l'île du portail. */
@Mixin(EnderEyeItem.class)
public abstract class EnderEyeItemMixin {
    @Redirect(method = "use", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;findNearestMapStructure(Lnet/minecraft/tags/TagKey;Lnet/minecraft/core/BlockPos;IZ)Lnet/minecraft/core/BlockPos;"))
    private BlockPos cobblemonluckyskyblock$pointToPortalIsland(ServerLevel level, TagKey<Structure> tag, BlockPos from, int radius, boolean skipKnown) {
        BlockPos island = PortalIsland.center(level);
        return island != null ? island : level.findNearestMapStructure(tag, from, radius, skipKnown);
    }
}
