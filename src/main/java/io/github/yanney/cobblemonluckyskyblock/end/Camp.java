package io.github.yanney.cobblemonluckyskyblock.end;

import com.cobblemon.mod.common.CobblemonBlocks;
import com.cobblemon.mod.common.block.entity.HealingMachineBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;

/**
 * Le camp à l'arrivée dans l'End : une machine de soin et une plaque qui ramène à la Ball.
 *
 * <p>Sans lui, une équipe K.O. contre Giratina n'avait qu'une issue : sauter dans le vide et perdre ses objets.</p>
 */
final class Camp {
    static final BlockPos HEALER = new BlockPos(94, Sanctuary.FLOOR_Y + 1, 3);
    static final BlockPos RETURN = new BlockPos(94, Sanctuary.FLOOR_Y + 1, -3);
    private static final BlockPos SIGN = RETURN.west();
    /** Panneau tourné vers l'est, donc vers le joueur qui arrive. */
    private static final int SIGN_EAST = 12;

    private Camp() {}

    static void build(ServerLevel end) {
        healer(end, HEALER, Direction.NORTH);
        end.setBlockAndUpdate(RETURN.below(), Blocks.CRYING_OBSIDIAN.defaultBlockState());
        end.setBlockAndUpdate(RETURN, Blocks.POLISHED_BLACKSTONE_PRESSURE_PLATE.defaultBlockState());
        end.setBlockAndUpdate(SIGN.below(), Blocks.QUARTZ_BRICKS.defaultBlockState());
        end.setBlockAndUpdate(SIGN, Blocks.DARK_OAK_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, SIGN_EAST));
        if (end.getBlockEntity(SIGN) instanceof SignBlockEntity sign) {
            sign.updateText(text -> text.setHasGlowingText(true)
                    .setMessage(1, Component.translatable("camp.cobblemonluckyskyblock.sign_1"))
                    .setMessage(2, Component.translatable("camp.cobblemonluckyskyblock.sign_2")), true);
            sign.setWaxed(true);
        }
    }

    /** Une machine de soin toujours chargée. */
    static void healer(ServerLevel end, BlockPos pos, Direction facing) {
        end.setBlockAndUpdate(pos.below(), Blocks.QUARTZ_BRICKS.defaultBlockState());
        end.setBlockAndUpdate(pos, CobblemonBlocks.HEALING_MACHINE.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing));
        if (end.getBlockEntity(pos) instanceof HealingMachineBlockEntity machine) {
            machine.setInfinite(true);
            machine.setHealingCharge(machine.getMaxCharge());
            machine.setChanged();
        }
    }

    /** Ramène au-dessus de la Ball un joueur debout sur la plaque. */
    static void tick(ServerPlayer player) {
        if (!player.isSpectator() && player.blockPosition().equals(RETURN)) {
            ServerLevel overworld = player.getServer().overworld();
            BlockPos spawn = overworld.getSharedSpawnPos();
            player.teleportTo(overworld, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, player.getYRot(), 0F);
        }
    }
}
