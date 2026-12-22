package io.github.yanney.cobblemonluckyskyblock.gametest;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.api.battles.model.actor.BattleActor;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.battles.BattleVictoryEvent;
import com.cobblemon.mod.common.battles.BattleRegistry;
import com.cobblemon.mod.common.battles.ShowdownActionRequest;
import com.cobblemon.mod.common.battles.SuccessfulBattleStart;
import com.cobblemon.mod.common.battles.ai.RandomBattleAI;
import com.cobblemon.mod.common.entity.npc.NPCEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.mojang.authlib.GameProfile;
import io.github.yanney.cobblemonluckyskyblock.CobblemonLuckySkyblock;
import io.github.yanney.cobblemonluckyskyblock.config.LuckyConfig;
import io.github.yanney.cobblemonluckyskyblock.trainer.TrainerBattles;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;

/** Les dresseurs de la Ligue : équipes valides, et combat complet contre le Rival avec une vraie Méga-Évolution. */
public class TrainerGameTest implements FabricGameTest {
    private static final List<BattleVictoryEvent> VICTORIES = new ArrayList<>();

    /** Une faute de frappe dans une équipe donnerait un Pokémon au hasard ou sans attaque : on vérifie chaque ligne. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void everyTeamLineIsValid(GameTestHelper helper) {
        for (LuckyConfig.Trainer trainer : LuckyConfig.get().league) {
            helper.assertTrue(trainer.team.size() == (trainer.id.equals("rival") ? 6 : 3), "taille de l'équipe " + trainer.id);
            for (String line : trainer.team) {
                Pokemon pokemon = TrainerBattles.createPokemon(line, 60);
                String species = pokemon.getSpecies().getResourceIdentifier().getPath();
                helper.assertTrue(species.equals(line.split(" ")[0]), "espèce inconnue : " + line);
                helper.assertTrue(pokemon.getSpecies().getImplemented(), "Pokémon sans modèle : " + line);
                helper.assertTrue(pokemon.getLevel() == 60, "niveau : " + line);
                List<String> moves = pokemon.getMoveSet().getMoves().stream().map(m -> m.getName()).sorted().toList();
                List<String> wanted = List.of(line.replaceAll(".*moves=(\\S+).*", "$1").split(",")).stream().sorted().toList();
                helper.assertTrue(moves.equals(wanted), "attaques de " + species + " : " + moves);
                helper.assertTrue(pokemon.heldItem().isEmpty() != line.contains("held_item="), "objet tenu : " + line);
            }
        }
        helper.succeed();
    }

    /** Combat joué jusqu'au bout. La Méga est constatée dans le journal de Showdown, pas seulement demandée. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "rival", timeoutTicks = 60000)
    public void rivalMegaEvolvesAndTheBattleEnds(GameTestHelper helper) {
        CobblemonEvents.BATTLE_VICTORY.subscribe(Priority.LOWEST, (Consumer<BattleVictoryEvent>) VICTORIES::add);
        for (int x = 0; x < 8; x++) {
            for (int z = 0; z < 8; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            }
        }
        ServerPlayer player = join(helper);
        for (String line : LuckyConfig.get().trainer("rival").team) {
            Cobblemon.INSTANCE.getStorage().getParty(player).add(TrainerBattles.createPokemon(line.replaceAll("held_item=\\S+", ""), 60));
        }
        // Le porteur de la gemme passe en tête : sinon le Rival peut gagner avant de l'envoyer, et le test ne prouverait rien.
        LuckyConfig.Trainer config = LuckyConfig.get().trainer("rival");
        List<String> megaFirst = new ArrayList<>(config.team);
        megaFirst.sort(Comparator.comparing(line -> !line.contains("mega_showdown:")));
        LuckyConfig.Trainer rival = new LuckyConfig.Trainer(config.id, config.name, config.levelOffset, megaFirst.toArray(String[]::new));
        int level = TrainerBattles.levelFor(player, rival);
        helper.assertTrue(level == 62, "niveau du Rival : " + level);
        NPCEntity npc = TrainerBattles.spawn(helper.getLevel(), Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(6, 1, 4))), 90F, rival, level);
        helper.assertTrue(npc != null, "le Rival n'est pas apparu");
        helper.assertTrue(TrainerBattles.challenge(player, npc) instanceof SuccessfulBattleStart, "le combat n'a pas démarré");
        PokemonBattle battle = BattleRegistry.INSTANCE.getBattleByParticipatingPlayer(player);
        helper.assertTrue(battle != null, "combat introuvable");
        helper.onEachTick(() -> {
            player.serverLevel().getChunkSource().move(player);
            playRandomly(player);
            if (VICTORIES.isEmpty()) {
                return;
            }
            VICTORIES.clear();
            List<String> log = Stream.concat(battle.getShowdownMessages().stream(), battle.getBattleLog().stream())
                    .flatMap(String::lines).distinct().toList();
            List<String> mega = log.stream().filter(line -> line.startsWith("|-mega|")).toList();
            npc.discard();
            player.getServer().getPlayerList().remove(player);
            if (mega.isEmpty()) {
                CobblemonLuckySkyblock.LOGGER.error("Journal du combat :\n{}", String.join("\n", log));
                helper.fail("aucune Méga-Évolution dans le combat");
            }
            CobblemonLuckySkyblock.LOGGER.info("Méga vue par Showdown : {}", mega);
            helper.succeed();
        });
    }

    /** Joue un coup au hasard dès que Cobblemon attend le choix du joueur. */
    private static void playRandomly(ServerPlayer player) {
        PokemonBattle battle = BattleRegistry.INSTANCE.getBattleByParticipatingPlayer(player);
        if (battle == null || battle.getEnded()) {
            return;
        }
        BattleActor actor = battle.getActor(player);
        if (actor == null || !actor.getMustChoose()) {
            return;
        }
        ShowdownActionRequest request = actor.getRequest();
        if (request == null || request.getWait()) {
            return;
        }
        RandomBattleAI ai = new RandomBattleAI();
        actor.setActionResponses(request.iterate(actor.getActivePokemon(),
                (active, moves, force) -> ai.choose(active, battle, actor.getSide(), moves, force)));
    }

    private static ServerPlayer join(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        GameProfile profile = new GameProfile(UUID.randomUUID(), "Joueur");
        ServerPlayer player = new ServerPlayer(server, helper.getLevel(), profile, ClientInformation.createDefault());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, player, CommonListenerCookie.createInitial(profile, false));
        Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 1, 4)));
        player.teleportTo(helper.getLevel(), at.x, at.y, at.z, 0F, 0F);
        player.setInvulnerable(true);
        return player;
    }
}
