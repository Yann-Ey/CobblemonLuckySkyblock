package io.github.yanney.cobblemonluckyskyblock.draw;

import io.github.yanney.cobblemonluckyskyblock.config.LuckyConfig;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LuckyDrawsTest {
    @Test
    void tierFollowsTheBreakCount() {
        LuckyConfig config = new LuckyConfig();
        assertEquals(0, config.tierIndex(149));
        assertEquals(1, config.tierIndex(150));
        assertEquals(2, config.tierIndex(749));
        assertEquals(3, config.tierIndex(5000));
    }

    @Test
    void weightsAreRespected() {
        RandomSource random = RandomSource.create(1);
        int heavy = 0;
        for (int i = 0; i < 10_000; i++) {
            String picked = LuckyDraws.pick(List.of("jamais", "lourd", "léger"), s -> s.equals("lourd") ? 3 : s.equals("léger") ? 1 : 0, random);
            assertEquals(false, picked.equals("jamais"));
            heavy += picked.equals("lourd") ? 1 : 0;
        }
        assertEquals(7500, heavy, 200);
        assertThrows(IllegalStateException.class, () -> LuckyDraws.pick(List.of("a"), s -> 0, random));
    }
}
