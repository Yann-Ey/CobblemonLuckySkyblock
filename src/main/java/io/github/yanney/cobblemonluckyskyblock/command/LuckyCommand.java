package io.github.yanney.cobblemonluckyskyblock.command;

import com.cobblemon.mod.common.battles.SuccessfulBattleStart;
import com.cobblemon.mod.common.entity.npc.NPCEntity;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.yanney.cobblemonluckyskyblock.config.LuckyConfig;
import io.github.yanney.cobblemonluckyskyblock.trainer.TrainerBattles;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Commandes opérateur : {@code /lucky dresseur <id>} fait apparaître un dresseur devant soi et lance le combat. */
public final class LuckyCommand {
    /** Distance du dresseur : assez loin pour voir les Pokémon, assez près pour que le combat démarre. */
    private static final double DISTANCE = 6;

    private LuckyCommand() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(
                Commands.literal("lucky").requires(source -> source.hasPermission(2))
                        .then(Commands.literal("dresseur").then(Commands.argument("id", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                        LuckyConfig.get().league.stream().map(t -> t.id), builder))
                                .executes(LuckyCommand::trainer)))));
    }

    private static int trainer(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        LuckyConfig.Trainer trainer = LuckyConfig.get().trainer(StringArgumentType.getString(ctx, "id"));
        if (trainer == null) {
            ctx.getSource().sendFailure(Component.translatable("command.cobblemonluckyskyblock.unknown_trainer"));
            return 0;
        }
        Vec3 pos = player.position().add(Vec3.directionFromRotation(0F, player.getYRot()).scale(DISTANCE));
        NPCEntity npc = TrainerBattles.spawn(player.serverLevel(), pos, player.getYRot() + 180F, trainer,
                TrainerBattles.levelFor(player, trainer));
        if (npc == null || !(TrainerBattles.challenge(player, npc) instanceof SuccessfulBattleStart)) {
            if (npc != null) {
                npc.discard();
            }
            ctx.getSource().sendFailure(Component.translatable("command.cobblemonluckyskyblock.battle_failed"));
            return 0;
        }
        return 1;
    }
}
