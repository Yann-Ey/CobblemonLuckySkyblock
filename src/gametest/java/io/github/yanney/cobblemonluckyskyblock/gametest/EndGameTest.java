package io.github.yanney.cobblemonluckyskyblock.gametest;

import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.pokemon.Pokemon;
import io.github.yanney.cobblemonluckyskyblock.config.LuckyConfig;
import io.github.yanney.cobblemonluckyskyblock.end.Sanctuary;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Map;

/** Ce qui casserait la fin de partie sans prévenir : Giratina mal décrit, ou chemin coupé jusqu'au portail. */
public class EndGameTest implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void giratinaIsTheExpectedBoss(GameTestHelper helper) {
        Pokemon giratina = PokemonProperties.Companion.parse(LuckyConfig.get().giratina).create();
        helper.assertTrue(giratina.getSpecies().getResourceIdentifier().getPath().equals("giratina"), "espèce : " + giratina.getSpecies());
        helper.assertTrue(giratina.getForm().getName().equals("Origin"), "forme : " + giratina.getForm().getName());
        helper.assertTrue(giratina.getLevel() == 75, "niveau : " + giratina.getLevel());
        List<String> moves = giratina.getMoveSet().getMoves().stream().map(m -> m.getName()).sorted().toList();
        helper.assertTrue(moves.equals(List.of("aurasphere", "dragonclaw", "earthpower", "shadowforce")), "attaques : " + moves);
        helper.succeed();
    }

    /** De l'arrivée (x = 97) à l'anneau : un sol sans trou, jamais plus d'une marche, et la place de passer. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void theWayToThePortalIsOpen(GameTestHelper helper) {
        Map<BlockPos, BlockState> plan = Sanctuary.plan();
        int ground = Sanctuary.FLOOR_Y;
        for (int x = 97; x > Sanctuary.RING_CENTER.getX(); x--) {
            int here = ground;
            while (plan.containsKey(new BlockPos(x, here + 1, 0))) {
                here++;
            }
            helper.assertTrue(plan.containsKey(new BlockPos(x, here, 0)), "trou en x = " + x);
            helper.assertTrue(here - ground <= 1, "marche trop haute en x = " + x);
            helper.assertFalse(plan.containsKey(new BlockPos(x, here + 2, 0)), "passage bouché en x = " + x);
            ground = here;
        }
        int sill = Sanctuary.RING_CENTER.getY() - Sanctuary.RING_RADIUS;
        helper.assertTrue(ground + 1 >= sill - 1, "le portail est trop haut : sol " + ground + ", ouverture " + sill);
        helper.succeed();
    }
}
