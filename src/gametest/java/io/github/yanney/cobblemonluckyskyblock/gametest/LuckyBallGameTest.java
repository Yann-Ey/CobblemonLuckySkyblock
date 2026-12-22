package io.github.yanney.cobblemonluckyskyblock.gametest;

import com.cobblemon.mod.common.CobblemonItems;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import io.github.yanney.cobblemonluckyskyblock.CobblemonLuckySkyblock;
import io.github.yanney.cobblemonluckyskyblock.ball.BallMotion;
import io.github.yanney.cobblemonluckyskyblock.ball.LuckyBall;
import io.github.yanney.cobblemonluckyskyblock.ball.LuckyBallBlock;
import io.github.yanney.cobblemonluckyskyblock.ball.LuckyBallBlockEntity;
import io.github.yanney.cobblemonluckyskyblock.config.LuckyConfig;
import io.github.yanney.cobblemonluckyskyblock.draw.Draw;
import io.github.yanney.cobblemonluckyskyblock.draw.LuckyDraws;
import io.github.yanney.cobblemonluckyskyblock.draw.LuckyState;
import io.github.yanney.cobblemonluckyskyblock.draw.Rewards;
import io.github.yanney.cobblemonluckyskyblock.draw.Surprises;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** La Poké Ball vivante : config valide, tirages équilibrés, casse et tremblement réels. */
public class LuckyBallGameTest implements FabricGameTest {
    private static final BlockPos BALL = new BlockPos(3, 2, 3);

    /** Un identifiant mal écrit serait ignoré en silence : l'objet ne sortirait jamais. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void everyIdInTheConfigExists(GameTestHelper helper) {
        LuckyConfig config = LuckyConfig.get();
        config.blocks.forEach(loot -> assertItem(helper, loot.id));
        config.items.forEach(loot -> assertItem(helper, loot.id));
        config.guarantees.stream().filter(g -> !g.value.equals(LuckyDraws.FLYING)).forEach(g -> assertItem(helper, g.value));
        config.surprises.forEach(s -> helper.assertTrue(Surprises.ALL.contains(s.id), "surprise inconnue : " + s.id));
        helper.assertTrue(config.tiers.size() == 4, "quatre paliers");
        helper.succeed();
    }

    private static void assertItem(GameTestHelper helper, String id) {
        helper.assertTrue(BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(id)), "objet inconnu : " + id);
    }

    /** Vingt parties de 1 000 casses : jamais bloqué, et des légendaires qui restent rares avant la Master Ball. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void simulatedGamesAreNeverStuck(GameTestHelper helper) {
        LuckyDraws.seed(20261222);
        int games = 20;
        int early = 0;
        Map<Draw.Kind, Integer> kinds = new EnumMap<>(Draw.Kind.class);
        for (int game = 0; game < games; game++) {
            LuckyState state = new LuckyState();
            for (int i = 1; i <= 1000; i++) {
                state.addBreak();
                Draw draw = LuckyDraws.next(helper.getLevel(), state);
                kinds.merge(draw.kind(), 1, Integer::sum);
                if (draw.kind() == Draw.Kind.POKEMON && draw.rare() && !draw.shiny() && i < 750) {
                    early++;
                }
            }
            for (LuckyConfig.Guarantee guarantee : LuckyConfig.get().guarantees) {
                helper.assertTrue(state.given(guarantee.value) >= guarantee.total, "garantie non tenue : " + guarantee.value);
            }
        }
        double average = (double) early / games;
        CobblemonLuckySkyblock.LOGGER.info("Tirages sur {} parties : {} ; légendaires avant la Master Ball : {} par partie", games, kinds, average);
        helper.assertTrue(average > 1 && average < 6, "légendaires avant la Master Ball : " + average);
        helper.succeed();
    }

    /** Une vraie casse par un joueur : la Ball reste, le compteur avance, quelque chose sort, le palier change. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "ball")
    public void breakingGivesSomethingAndKeepsTheBall(GameTestHelper helper) {
        helper.setBlock(BALL, LuckyBall.BLOCK);
        BlockPos pos = helper.absolutePos(BALL);
        ServerPlayer player = SimulatedPlayer.join(helper, BALL.above());
        LuckyState state = LuckyState.get(helper.getLevel());
        state.setBreaks(149);
        state.addGiven("minecraft:dirt", -state.given("minecraft:dirt")); // il manque de la terre : tirage garanti, donc prévisible
        player.gameMode.destroyBlock(pos);
        helper.assertTrue(state.breaks() == 150, "compteur : " + state.breaks());
        helper.assertTrue(helper.getBlockState(BALL).is(LuckyBall.BLOCK), "la Ball a disparu");
        helper.assertTrue(helper.getBlockState(BALL).getValue(LuckyBallBlock.TIER) == 2, "la Ball n'est pas passée en Super Ball");
        helper.assertItemEntityPresent(Items.DIRT, BALL.above(), 2);
        SimulatedPlayer.leave(player);
        helper.succeed();
    }

    /** Tirage rare : rien pendant le tremblement, puis l'objet. Et un légendaire sort bien en vrai. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "rare", timeoutTicks = 200)
    public void rareDrawsWaitForTheThreeShakes(GameTestHelper helper) {
        helper.setBlock(BALL, LuckyBall.BLOCK);
        BlockPos pos = helper.absolutePos(BALL);
        LuckyBallBlockEntity ball = helper.getBlockEntity(BALL);
        Draw masterBall = new Draw(Draw.Kind.ITEM, "cobblemon:master_ball", 1, 0, false, true);
        helper.assertTrue(LuckyBall.release(helper.getLevel(), pos, masterBall), "tirage refusé");
        helper.assertTrue(!LuckyBall.release(helper.getLevel(), pos, masterBall), "la Ball accepte un tirage pendant qu'elle tremble");
        helper.runAfterDelay(BallMotion.RARE_TICKS - 5, () -> {
            helper.assertTrue(ball.isShaking(), "le tremblement est trop court");
            helper.assertItemEntityNotPresent(CobblemonItems.MASTER_BALL, BALL.above(), 2);
        });
        helper.runAfterDelay(BallMotion.RARE_TICKS + 5, () -> {
            helper.assertItemEntityPresent(CobblemonItems.MASTER_BALL, BALL.above(), 2);
            LuckyBall.release(helper.getLevel(), pos, LuckyDraws.legendary(3));
        });
        helper.runAfterDelay(BallMotion.RARE_TICKS * 2 + 15, () -> {
            List<PokemonEntity> pokemon = helper.getLevel().getEntitiesOfClass(PokemonEntity.class, new AABB(pos).inflate(12));
            helper.assertTrue(pokemon.stream().anyMatch(p -> LuckyDraws.isLegendary(p.getPokemon().getSpecies()) && p.getPokemon().getLevel() == 70),
                    "aucun légendaire de niveau 70 : " + pokemon);
            pokemon.forEach(Entity::discard);
            helper.killAllEntitiesOfClass(ItemEntity.class);
            helper.succeed();
        });
    }

    /** Électrode explose sans casser l'île ; la nuée et la pluie de bonbons sortent bien. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "surprises", timeoutTicks = 200)
    public void surprisesHappenAndNeverBreakTheIsland(GameTestHelper helper) {
        helper.setBlock(BALL, LuckyBall.BLOCK);
        helper.setBlock(BALL.east(), Blocks.DIRT);
        BlockPos pos = helper.absolutePos(BALL);
        for (String surprise : List.of(Surprises.CANDY_RAIN, Surprises.ZUBATS, Surprises.ELECTRODE)) {
            LuckyBall.release(helper.getLevel(), pos, new Draw(Draw.Kind.SURPRISE, surprise, 1, 0, false, false));
        }
        AABB around = new AABB(pos).inflate(16);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(count(helper, around, "zubat") == LuckyConfig.get().zubatCount, "Nosferapti : " + count(helper, around, "zubat"));
            helper.assertTrue(count(helper, around, "electrode") == 1, "Électrode absent");
            helper.assertItemEntityPresent(CobblemonItems.EXPERIENCE_CANDY_S, BALL.above(), 3);
        });
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(count(helper, around, "electrode") == 0, "Électrode n'a pas explosé");
            helper.assertBlockPresent(Blocks.DIRT, BALL.east());
            helper.getLevel().getEntitiesOfClass(PokemonEntity.class, around).forEach(Entity::discard);
            helper.killAllEntitiesOfClass(ItemEntity.class);
            helper.succeed();
        });
    }

    private static long count(GameTestHelper helper, AABB box, String species) {
        return helper.getLevel().getEntitiesOfClass(PokemonEntity.class, box).stream()
                .filter(p -> p.getPokemon().getSpecies().getResourceIdentifier().getPath().equals(species)).count();
    }

    /** Les objets nécessaires pour finir ne s'effacent pas par terre, même avec un inventaire plein. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void neededItemsNeverDespawn(GameTestHelper helper) {
        BlockPos ball = helper.absolutePos(BALL);
        Rewards.give(helper.getLevel(), ball, new Draw(Draw.Kind.ITEM, "minecraft:ender_eye", 1, 0, false, false));
        Rewards.give(helper.getLevel(), ball, new Draw(Draw.Kind.BLOCK, "minecraft:cobblestone", 1, 0, false, false));
        for (ItemEntity item : helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(ball).inflate(2))) {
            boolean forever = item.getAge() < -30_000; // âge que Minecraft donne aux objets éternels
            helper.assertTrue(forever == item.getItem().is(Items.ENDER_EYE), item.getItem() + " : âge " + item.getAge());
        }
        helper.succeed();
    }
}
