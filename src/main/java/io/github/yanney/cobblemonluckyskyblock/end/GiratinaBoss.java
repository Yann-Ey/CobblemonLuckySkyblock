package io.github.yanney.cobblemonluckyskyblock.end;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.battles.model.actor.BattleActor;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.battles.actor.PokemonBattleActor;
import com.cobblemon.mod.common.battles.ai.StrongBattleAI;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import io.github.yanney.cobblemonluckyskyblock.CobblemonLuckySkyblock;
import io.github.yanney.cobblemonluckyskyblock.config.LuckyConfig;
import io.github.yanney.cobblemonluckyskyblock.mixin.AIBattleActorAccessor;
import io.github.yanney.cobblemonluckyskyblock.trainer.TrainerBattles;
import kotlin.Unit;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Giratina, gardien du sanctuaire.
 *
 * <ol>
 *   <li>Un joueur entre dans l'arène : le sol gronde pendant {@code giratinaRiseTicks}.</li>
 *   <li>Giratina surgit sous sa Forme Originelle, avec une barre de boss. Il ne quitte pas l'arène.</li>
 *   <li>Les Balls rebondissent sur lui tant qu'il a trop de vie ({@code giratinaCatchHealth}).</li>
 *   <li>Capturé ou K.O., il laisse le {@link LeaguePortal} s'ouvrir.</li>
 * </ol>
 */
public final class GiratinaBoss {
    /** Il surgit entre le centre de l'arène et l'anneau, face au joueur qui arrive. */
    private static final BlockPos SPOT = new BlockPos(-9, Sanctuary.FLOOR_Y + 1, 0);
    private static final float FACING_EAST = -90F;
    private static final double WAKE_DISTANCE = 13;
    private static final double LEASH = 16;
    private static final double BAR_DISTANCE = 80;

    private static ServerBossEvent bar;
    /** Giratina était en combat au dernier contrôle. */
    private static boolean fighting;

    private GiratinaBoss() {}

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(GiratinaBoss::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            bar = null;
            fighting = false;
        });
        CobblemonEvents.POKEMON_CAPTURED.subscribe(Priority.NORMAL, event -> {
            MinecraftServer server = event.getPlayer().getServer();
            EndProgress progress = EndProgress.get(server);
            if (event.getPokemon().getUuid().equals(progress.giratinaPokemon)) {
                beaten(server, progress);
            }
            return Unit.INSTANCE;
        });
        CobblemonEvents.BATTLE_STARTED_PRE.subscribe(Priority.NORMAL, event -> {
            event.getBattle().getActors().forEach(GiratinaBoss::sharpen);
            return Unit.INSTANCE;
        });
        CobblemonEvents.THROWN_POKEBALL_HIT.subscribe(Priority.NORMAL, event -> {
            PokemonEntity target = event.getPokemon();
            if (target.level() instanceof ServerLevel level
                    && target.getUUID().equals(EndProgress.get(level.getServer()).giratinaEntity)
                    && healthRatio(target.getPokemon()) > LuckyConfig.get().giratinaCatchHealth) {
                event.cancel();
                if (event.getPokeBall().getOwner() instanceof ServerPlayer thrower) {
                    thrower.displayClientMessage(Component.translatable("giratina.cobblemonluckyskyblock.too_strong"), true);
                }
            }
            return Unit.INSTANCE;
        });
    }

    /** Donne une vraie IA à Giratina, que Cobblemon ferait jouer au hasard comme tout Pokémon sauvage. */
    private static void sharpen(BattleActor actor) {
        if (actor instanceof PokemonBattleActor wild && wild.getEntity() != null
                && wild.getEntity().getUUID().equals(EndProgress.get(wild.getEntity().getServer()).giratinaEntity)) {
            ((AIBattleActorAccessor) wild).cobblemonluckyskyblock$setBattleAI(new StrongBattleAI(LuckyConfig.get().giratinaSkill));
        }
    }

    /** Réveille Giratina tout de suite. @return faux s'il est déjà là ou déjà battu */
    public static boolean wake(MinecraftServer server) {
        ServerLevel end = DistortionWorld.level(server);
        EndProgress progress = EndProgress.get(server);
        if (end == null || progress.giratinaAt != 0 || progress.giratinaBeaten) {
            return false;
        }
        progress.giratinaAt = end.getGameTime() + LuckyConfig.get().giratinaRiseTicks;
        progress.setDirty();
        end.playSound(null, SPOT, SoundEvents.WARDEN_EMERGE, SoundSource.HOSTILE, 4F, 0.6F);
        return true;
    }

    private static void tick(MinecraftServer server) {
        ServerLevel end = DistortionWorld.level(server);
        if (end == null || end.players().isEmpty()) {
            return;
        }
        EndProgress progress = EndProgress.get(server);
        if (progress.giratinaBeaten) {
            return;
        }
        if (progress.giratinaAt == 0) {
            Vec3 center = new Vec3(0.5, Sanctuary.FLOOR_Y + 1, 0.5);
            if (end.players().stream().anyMatch(p -> !p.isSpectator() && p.position().closerThan(center, WAKE_DISTANCE))) {
                wake(server);
            }
        } else if (progress.giratinaEntity == null) {
            rumble(end);
            if (end.getGameTime() >= progress.giratinaAt) {
                rise(end, progress);
            }
        } else if (server.getTickCount() % 10 == 0) {
            watch(end, progress);
        }
    }

    private static void rumble(ServerLevel end) {
        end.sendParticles(ParticleTypes.REVERSE_PORTAL, SPOT.getX() + 0.5, SPOT.getY() + 0.5, SPOT.getZ() + 0.5, 40, 2.5, 0.3, 2.5, 0.15);
        end.sendParticles(ParticleTypes.LARGE_SMOKE, SPOT.getX() + 0.5, SPOT.getY(), SPOT.getZ() + 0.5, 12, 3, 0.2, 3, 0.02);
    }

    private static void rise(ServerLevel end, EndProgress progress) {
        PokemonEntity giratina = PokemonProperties.Companion.parse(LuckyConfig.get().giratina).createEntity(end, null);
        adaptLevel(end, giratina.getPokemon());
        giratina.moveTo(SPOT.getX() + 0.5, SPOT.getY(), SPOT.getZ() + 0.5, FACING_EAST, 0F);
        giratina.setYHeadRot(FACING_EAST);
        giratina.setPersistenceRequired();
        if (!end.addFreshEntity(giratina)) {
            return; // on réessaie au tick suivant
        }
        progress.giratinaEntity = giratina.getUUID();
        progress.giratinaPokemon = giratina.getPokemon().getUuid();
        progress.giratinaPos = SPOT;
        progress.setDirty();
        end.sendParticles(ParticleTypes.EXPLOSION_EMITTER, SPOT.getX() + 0.5, SPOT.getY() + 2, SPOT.getZ() + 0.5, 3, 2, 1, 2, 0);
        end.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, SPOT.getX() + 0.5, SPOT.getY() + 1, SPOT.getZ() + 0.5, 200, 3, 2, 3, 0.2);
        end.playSound(null, SPOT, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 5F, 0.5F);
        Announce.title(end.players(), Component.translatable("giratina.cobblemonluckyskyblock.title"),
                Component.translatable("giratina.cobblemonluckyskyblock.subtitle"));
        CobblemonLuckySkyblock.LOGGER.info("Giratina surgit (niveau {})", giratina.getPokemon().getLevel());
    }

    /** Monte Giratina au-dessus de l'équipe la plus forte présente. Il ne descend jamais sous le niveau de la config. */
    private static void adaptLevel(ServerLevel end, Pokemon giratina) {
        int offset = LuckyConfig.get().giratinaLevelOffset;
        int level = end.players().stream().filter(player -> !player.isSpectator())
                .mapToInt(player -> TrainerBattles.levelFor(player, offset)).max().orElse(1);
        if (level > giratina.getLevel()) {
            giratina.setLevel(level);
            giratina.heal();
        }
    }

    /** Tient la barre de boss, garde Giratina dans l'arène et repère sa défaite. */
    private static void watch(ServerLevel end, EndProgress progress) {
        if (!(end.getEntity(progress.giratinaEntity) instanceof PokemonEntity giratina)) {
            // Disparu alors que sa zone est chargée : on n'enferme pas le joueur dans l'End.
            if (end.areEntitiesLoaded(ChunkPos.asLong(progress.giratinaPos))) {
                beaten(end.getServer(), progress);
            }
            return;
        }
        progress.giratinaPos = giratina.blockPosition();
        progress.setDirty();
        if (giratina.getPokemon().isFainted()) {
            beaten(end.getServer(), progress);
            return;
        }
        if (giratina.isBattling()) {
            fighting = true;
        } else {
            adaptLevel(end, giratina.getPokemon()); // à chaque contrôle : l'équipe a pu progresser depuis la dernière visite
            if (fighting) {
                // Défaite ou fuite du joueur : sans ça, il suffirait de revenir l'user combat après combat.
                fighting = false;
                giratina.getPokemon().heal();
                Announce.actionBar(end.players(), Component.translatable("giratina.cobblemonluckyskyblock.recovers"));
            }
        }
        if (!giratina.isBattling() && !giratina.position().closerThan(Vec3.atBottomCenterOf(SPOT), LEASH)) {
            giratina.teleportTo(SPOT.getX() + 0.5, SPOT.getY(), SPOT.getZ() + 0.5);
            giratina.setDeltaMovement(Vec3.ZERO);
        }
        updateBar(end, giratina);
    }

    private static void updateBar(ServerLevel end, PokemonEntity giratina) {
        if (bar == null) {
            bar = new ServerBossEvent(Component.translatable("giratina.cobblemonluckyskyblock.title"),
                    BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
            bar.setDarkenScreen(true);
        }
        bar.setProgress(healthRatio(giratina.getPokemon()));
        for (ServerPlayer player : List.copyOf(bar.getPlayers())) {
            if (player.level() != end || player.distanceTo(giratina) > BAR_DISTANCE) {
                bar.removePlayer(player);
            }
        }
        for (ServerPlayer player : end.players()) {
            if (player.distanceTo(giratina) <= BAR_DISTANCE) {
                bar.addPlayer(player);
            }
        }
    }

    private static float healthRatio(Pokemon pokemon) {
        return Math.clamp((float) pokemon.getCurrentHealth() / Math.max(1, pokemon.getMaxHealth()), 0F, 1F);
    }

    private static void beaten(MinecraftServer server, EndProgress progress) {
        if (progress.giratinaBeaten) {
            return;
        }
        progress.giratinaBeaten = true;
        progress.setDirty();
        if (bar != null) {
            bar.removeAllPlayers();
            bar = null;
        }
        CobblemonLuckySkyblock.LOGGER.info("Giratina battu : le portail s'ouvre");
        LeaguePortal.open(server);
    }
}
