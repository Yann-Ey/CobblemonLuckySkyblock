package io.github.yanney.cobblemonluckyskyblock.trainer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TrainerLevelTest {
    @Test
    void followsThePlayerTeamAndStaysInBounds() {
        assertEquals(62, TrainerBattles.scaledLevel(360, 6, 2));
        assertEquals(100, TrainerBattles.scaledLevel(600, 6, 2));
        assertEquals(1, TrainerBattles.scaledLevel(1, 1, -2));
        assertEquals(1, TrainerBattles.scaledLevel(0, 0, 0));
    }
}
