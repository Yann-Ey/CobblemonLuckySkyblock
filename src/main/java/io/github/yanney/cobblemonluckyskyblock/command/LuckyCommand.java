package io.github.yanney.cobblemonluckyskyblock.command;

import com.cobblemon.mod.common.battles.SuccessfulBattleStart;
import com.cobblemon.mod.common.entity.npc.NPCEntity;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.yanney.cobblemonluckyskyblock.ball.LuckyBall;
import io.github.yanney.cobblemonluckyskyblock.config.LuckyConfig;
import io.github.yanney.cobblemonluckyskyblock.draw.Draw;
import io.github.yanney.cobblemonluckyskyblock.draw.LuckyDraws;
import io.github.yanney.cobblemonluckyskyblock.draw.LuckyState;
import io.github.yanney.cobblemonluckyskyblock.trainer.TrainerBattles;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Commandes opérateur, pour tester vite et comme plan de secours en tournage :
 * {@code /lucky dresseur <id>}, {@code /lucky palier <1-4>}, {@code /lucky tirer <sorte>}, {@code /lucky graine <nombre>}.
 */
public final class LuckyCommand {
    /** Distance du dresseur : assez loin pour voir les Pokémon, assez près pour que le combat démarre. */
    private static final double DISTANCE = 6;

    private static final List<String> DRAWS = List.of("bloc", "objet", "pokemon", "legendaire", "surprise");

    private LuckyCommand() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(
                Commands.literal("lucky").requires(source -> source.hasPermission(2))
                        .then(Commands.literal("dresseur").then(Commands.argument("id", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                        LuckyConfig.get().league.stream().map(t -> t.id), builder))
                                .executes(LuckyCommand::trainer)))
                        .then(Commands.literal("palier").then(Commands.argument("numero", IntegerArgumentType.integer(1, 4))
                                .executes(LuckyCommand::tier)))
                        .then(Commands.literal("graine").then(Commands.argument("valeur", LongArgumentType.longArg())
                                .executes(ctx -> {
                                    LuckyDraws.seed(LongArgumentType.getLong(ctx, "valeur"));
                                    ctx.getSource().sendSuccess(() -> Component.translatable("command.cobblemonluckyskyblock.seed"), true);
                                    return 1;
                                })))
                        .then(Commands.literal("tirer").then(Commands.argument("sorte", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(DRAWS, builder))
                                .executes(LuckyCommand::draw)))));
    }

    /** Passe directement à un palier : le compteur de casses est mis au début de ce palier. */
    private static int tier(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        ServerLevel world = ctx.getSource().getServer().overworld();
        int tier = Math.min(IntegerArgumentType.getInteger(ctx, "numero"), LuckyConfig.get().tiers.size());
        BlockPos ball = ball(ctx, world);
        if (ball == null) {
            return 0;
        }
        LuckyState.get(world).setBreaks(LuckyConfig.get().tiers.get(tier - 1).fromBreak);
        LuckyBall.showTier(world, ball, tier, player);
        return 1;
    }

    /** Fait sortir tout de suite un tirage de la sorte demandée, au palier actuel. */
    private static int draw(CommandContext<CommandSourceStack> ctx) {
        ServerLevel world = ctx.getSource().getServer().overworld();
        BlockPos ball = ball(ctx, world);
        if (ball == null) {
            return 0;
        }
        int tier = LuckyConfig.get().tierIndex(LuckyState.get(world).breaks());
        Draw draw = switch (StringArgumentType.getString(ctx, "sorte")) {
            case "bloc" -> LuckyDraws.random(Draw.Kind.BLOCK, tier);
            case "objet" -> LuckyDraws.random(Draw.Kind.ITEM, tier);
            case "pokemon" -> LuckyDraws.random(Draw.Kind.POKEMON, tier);
            case "surprise" -> LuckyDraws.random(Draw.Kind.SURPRISE, tier);
            case "legendaire" -> LuckyDraws.legendary(tier);
            default -> null;
        };
        if (draw == null || !LuckyBall.release(world, ball, draw)) {
            ctx.getSource().sendFailure(Component.translatable("command.cobblemonluckyskyblock.draw_failed"));
            return 0;
        }
        return 1;
    }

    /** La Ball du monde (juste sous le point d'apparition), ou {@code null} avec un message si elle n'y est pas. */
    private static BlockPos ball(CommandContext<CommandSourceStack> ctx, ServerLevel world) {
        BlockPos pos = world.getSharedSpawnPos().below();
        if (world.getBlockState(pos).is(LuckyBall.BLOCK)) {
            return pos;
        }
        ctx.getSource().sendFailure(Component.translatable("command.cobblemonluckyskyblock.no_ball"));
        return null;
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
