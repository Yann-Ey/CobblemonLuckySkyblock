package io.github.yanney.cobblemonluckyskyblock.end;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.battles.model.actor.BattleActor;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.storage.party.PlayerPartyStore;
import com.cobblemon.mod.common.battles.actor.PlayerBattleActor;
import com.cobblemon.mod.common.battles.pokemon.BattlePokemon;
import com.cobblemon.mod.common.pokemon.Pokemon;
import io.github.yanney.cobblemonluckyskyblock.CobblemonLuckySkyblock;
import io.github.yanney.cobblemonluckyskyblock.config.LuckyConfig;
import io.github.yanney.cobblemonluckyskyblock.show.Show;
import io.github.yanney.cobblemonluckyskyblock.trainer.TrainerBattles;
import kotlin.Unit;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * La Tour de la Ligue, loin du sanctuaire : on arrive à son pied par le {@link LeaguePortal}, une plaque de pression
 * mène au sommet, et le Rival (un vrai joueur) y attend le combat final.
 *
 * <p>La tour vient de « Radical Gyms &amp; Structures » (JayOnline, licence MIT), convertie par
 * {@code tools/assets/convert_league_tower.py}. Ses 200 000 blocs se posent un peu à chaque tick dès la première
 * arrivée dans l'End : elle est prête bien avant la fin du combat contre Giratina.</p>
 */
public final class LeagueTower {
    /** Coin de la tour. À 1 000 blocs du sanctuaire : on ne la voit pas avant d'avoir passé le portail. */
    static final BlockPos ORIGIN = new BlockPos(-1036, 40, -36);
    /** Au pied, sur le parvis, face à l'entrée. */
    static final Vec3 FOOT = Vec3.atLowerCornerOf(ORIGIN).add(36.5, 2, 4.5);
    /** Machine de soin au pied : on sort du combat contre Giratina, et le Rival attend en haut. */
    static final BlockPos HEALER = ORIGIN.offset(33, 2, 6);
    /** Plaque de pression du premier étage. */
    static final BlockPos LIFT = ORIGIN.offset(36, 11, 61);
    /** Arrivée au sommet, face au Rival. */
    static final Vec3 TOP = Vec3.atLowerCornerOf(ORIGIN).add(36.5, 137.1, 61.5);
    /** Place du Rival, sur l'estrade. */
    static final Vec3 RIVAL_SPOT = Vec3.atLowerCornerOf(ORIGIN).add(36.5, 138.1, 38.5);

    private static final float SOUTH = 0F;
    private static final float NORTH = 180F;
    private static final double TOP_RANGE = 50;
    private static final int ROCK_RADIUS = 36;
    private static final int ROCK_DEPTH = 26;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    /** Un bloc à poser ; {@code data} est son contenu (panneau, vitrine), ou {@code null}. */
    private record Placement(BlockPos pos, BlockState state, CompoundTag data) {}

    /**
     * Joueurs qui touchent le portail. On les déplace à la fin du tick : pendant qu'il traite un pas du joueur,
     * Minecraft remet ensuite sa position à la fin de ce pas et annulerait la téléportation.
     */
    private static final Set<UUID> ARRIVING = new HashSet<>();

    /** Plan chargé pendant la pose seulement. */
    private static List<Placement> plan;

    private LeagueTower() {}

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(LeagueTower::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            plan = null;
            ARRIVING.clear();
        });
        CobblemonEvents.BATTLE_VICTORY.subscribe(Priority.NORMAL, event -> {
            onVictory(event.getWinners(), event.getLosers());
            return Unit.INSTANCE;
        });
    }

    private static void tick(MinecraftServer server) {
        ServerLevel end = DistortionWorld.level(server);
        if (end == null || end.players().isEmpty()) {
            return;
        }
        EndProgress progress = EndProgress.get(server);
        if (!progress.towerDone) {
            build(end, progress, LuckyConfig.get().towerBlocksPerTick);
        }
        for (ServerPlayer player : List.copyOf(end.players())) {
            if (ARRIVING.remove(player.getUUID())) {
                arrive(player);
            } else if (!player.isSpectator() && player.blockPosition().equals(LIFT)) {
                rideToTop(player, progress);
            } else {
                Camp.tick(player);
            }
        }
    }

    /** Pose la suite de la tour, au plus {@code budget} blocs. */
    static void build(ServerLevel end, EndProgress progress, int budget) {
        if (plan == null) {
            plan = loadPlan(end);
        }
        int stop = (int) Math.min(plan.size(), (long) progress.towerPlaced + Math.max(1, budget));
        for (int i = progress.towerPlaced; i < stop; i++) {
            Placement placement = plan.get(i);
            end.setBlock(placement.pos, placement.state, FLAGS);
            if (placement.data != null && end.getBlockEntity(placement.pos) instanceof BlockEntity entity) {
                entity.loadWithComponents(placement.data, end.registryAccess());
                entity.setChanged();
            }
        }
        progress.towerPlaced = stop;
        if (stop == plan.size()) {
            Camp.healer(end, HEALER, Direction.NORTH);
            progress.towerDone = true;
            CobblemonLuckySkyblock.LOGGER.info("Tour de la Ligue posée : {} blocs", stop);
            plan = null;
        }
        progress.setDirty();
    }

    /** Pose tout ce qui manque d'un coup : quelqu'un arrive, la tour doit être là. */
    private static void finish(ServerLevel end) {
        EndProgress progress = EndProgress.get(end.getServer());
        if (!progress.towerDone) {
            build(end, progress, Integer.MAX_VALUE);
        }
    }

    private static List<Placement> loadPlan(ServerLevel level) {
        CompoundTag root;
        String path = "/data/" + CobblemonLuckySkyblock.MOD_ID + "/structure/league_tower.nbt";
        try (InputStream in = LeagueTower.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IOException("Fichier absent du mod : " + path);
            }
            root = NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        HolderGetter<Block> blocks = level.holderLookup(Registries.BLOCK);
        List<BlockState> palette = new ArrayList<>();
        for (Tag entry : root.getList("palette", Tag.TAG_COMPOUND)) {
            palette.add(NbtUtils.readBlockState(blocks, (CompoundTag) entry));
        }
        List<Placement> placements = new ArrayList<>(rock());
        for (Tag entry : root.getList("blocks", Tag.TAG_COMPOUND)) {
            CompoundTag block = (CompoundTag) entry;
            ListTag pos = block.getList("pos", Tag.TAG_INT);
            placements.add(new Placement(ORIGIN.offset(pos.getInt(0), pos.getInt(1), pos.getInt(2)),
                    palette.get(block.getInt("state")), block.contains("nbt") ? block.getCompound("nbt") : null));
        }
        // Chunk par chunk, de bas en haut : beaucoup plus rapide, et toujours dans le même ordre après une reprise.
        placements.sort(Comparator.comparingInt((Placement p) -> p.pos.getX() >> 4).thenComparingInt(p -> p.pos.getZ() >> 4)
                .thenComparing(Placement::pos));
        return placements;
    }

    /** Le rocher flottant sous la tour, en pointe comme celui de l'arène. */
    private static List<Placement> rock() {
        RandomSource random = RandomSource.create(487);
        Block[] stones = {Blocks.DEEPSLATE, Blocks.COBBLED_DEEPSLATE, Blocks.TUFF, Blocks.BLACKSTONE};
        List<Placement> placements = new ArrayList<>();
        for (int x = -ROCK_RADIUS; x <= ROCK_RADIUS; x++) {
            for (int z = -ROCK_RADIUS; z <= ROCK_RADIUS; z++) {
                double edge = 1 - Math.sqrt(x * x + z * z) / ROCK_RADIUS;
                if (edge < 0) {
                    continue;
                }
                int depth = 1 + (int) (ROCK_DEPTH * Math.pow(edge, 0.8)) + random.nextInt(3);
                for (int dy = 1; dy <= depth; dy++) {
                    placements.add(new Placement(ORIGIN.offset(36 + x, -dy, 38 + z),
                            stones[random.nextInt(stones.length)].defaultBlockState(), null));
                }
            }
        }
        return placements;
    }

    /** Un joueur touche le portail : il arrivera à la fin du tick. */
    static void enterPortal(ServerPlayer player) {
        ARRIVING.add(player.getUUID());
    }

    private static void arrive(ServerPlayer player) {
        ServerLevel end = DistortionWorld.level(player.getServer());
        if (end == null) {
            return;
        }
        finish(end);
        move(end, player, FOOT, SOUTH);
        Show.sign(List.of(player), Component.translatable("tower.cobblemonluckyskyblock.title"),
                Component.translatable("tower.cobblemonluckyskyblock.subtitle"));
    }

    private static void rideToTop(ServerPlayer player, EndProgress progress) {
        ServerLevel end = player.serverLevel();
        move(end, player, TOP, NORTH);
        ServerPlayer rival = progress.rival == null ? null : end.getServer().getPlayerList().getPlayer(progress.rival);
        if (rival != null && rival != player && rival.level() == end && rival.position().closerThan(TOP, TOP_RANGE)) {
            end.playSound(null, BlockPos.containing(RIVAL_SPOT), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 3F, 0.8F);
            end.sendParticles(ParticleTypes.END_ROD, RIVAL_SPOT.x, RIVAL_SPOT.y + 1, RIVAL_SPOT.z, 150, 2, 2, 2, 0.15);
            Show.versus(List.of(player, rival), player, rival);
        }
    }

    private static void move(ServerLevel end, ServerPlayer player, Vec3 to, float yaw) {
        player.teleportTo(end, to.x, to.y, to.z, yaw, 0F);
        end.playSound(null, BlockPos.containing(to), SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, 1F, 1F);
    }

    /**
     * Place un joueur au sommet comme Rival. S'il n'a aucun Pokémon, il reçoit l'équipe du Rival de la config,
     * au niveau moyen de l'équipe du challenger plus l'écart prévu.
     *
     * @return faux hors d'un Lucky Skyblock
     */
    public static boolean placeRival(ServerPlayer rival, ServerPlayer challenger) {
        ServerLevel end = DistortionWorld.level(rival.getServer());
        if (end == null) {
            return false;
        }
        finish(end);
        LuckyConfig.Trainer trainer = LuckyConfig.get().trainer("rival");
        PlayerPartyStore party = Cobblemon.INSTANCE.getStorage().getParty(rival);
        if (party.occupied() == 0 && trainer != null) {
            int level = TrainerBattles.levelFor(challenger, trainer);
            trainer.team.forEach(line -> party.add(TrainerBattles.createPokemon(line, level)));
        }
        EndProgress progress = EndProgress.get(rival.getServer());
        progress.rival = rival.getUUID();
        progress.setDirty();
        move(end, rival, RIVAL_SPOT, SOUTH);
        return true;
    }

    /** Fin du combat entre le Rival et l'autre joueur, au sommet : feux d'artifice et nom du vainqueur. */
    private static void onVictory(List<BattleActor> winners, List<BattleActor> losers) {
        ServerPlayer winner = player(winners);
        ServerPlayer loser = player(losers);
        if (winner == null || loser == null || winner.level() != DistortionWorld.level(winner.getServer())
                || !winner.position().closerThan(TOP, TOP_RANGE)) {
            return;
        }
        UUID rival = EndProgress.get(winner.getServer()).rival;
        if (!winner.getUUID().equals(rival) && !loser.getUUID().equals(rival)) {
            return;
        }
        ServerLevel end = winner.serverLevel();
        end.playSound(null, winner.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 3F, 1F);
        end.playSound(null, winner.blockPosition(), SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.PLAYERS, 3F, 1F);
        end.sendParticles(ParticleTypes.FIREWORK, winner.getX(), winner.getY() + 3, winner.getZ(), 300, 3, 2, 3, 0.2);
        List<Pokemon> team = team(winners);
        Show.hall(end.players(), Component.translatable("champion.cobblemonluckyskyblock.title", winner.getName()),
                Show.side(winner.getGameProfile().getName(), team), team, Show.side(loser.getGameProfile().getName(), team(losers)));
    }

    /** L'équipe alignée, dans son état de fin de combat. */
    private static List<Pokemon> team(List<BattleActor> actors) {
        return actors.getFirst().getPokemonList().stream().map(BattlePokemon::getEffectedPokemon).toList();
    }

    private static ServerPlayer player(List<BattleActor> actors) {
        return actors.size() == 1 && actors.getFirst() instanceof PlayerBattleActor actor ? actor.getEntity() : null;
    }
}
