package io.github.yanney.cobblemonluckyskyblock.draw;

import com.cobblemon.mod.common.CobblemonSounds;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import io.github.yanney.cobblemonluckyskyblock.CobblemonLuckySkyblock;
import io.github.yanney.cobblemonluckyskyblock.config.LuckyConfig;
import io.github.yanney.cobblemonluckyskyblock.show.NoticePayload;
import io.github.yanney.cobblemonluckyskyblock.show.Show;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Fait sortir de la Ball ce qui a été tiré. */
public final class Rewards {
    /** Rayon autour de la Ball où chercher un sol pour un Pokémon. */
    private static final int SPAWN_RADIUS = 5;

    private Rewards() {}

    public static void give(ServerLevel level, BlockPos ball, Draw draw) {
        switch (draw.kind()) {
            case BLOCK, ITEM -> dropItem(level, ball, draw);
            case POKEMON -> spawnPokemon(level, ball, draw);
            case SURPRISE -> Surprises.start(level, ball, draw.value());
        }
    }

    private static void dropItem(ServerLevel level, BlockPos ball, Draw draw) {
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(draw.value()));
        int left = draw.count();
        while (left > 0) { // par piles valides : une épée ou une selle ne s'empile pas
            int size = Math.min(left, item.getDefaultMaxStackSize());
            ItemEntity dropped = pop(level, ball, new ItemStack(item, size), 0, 0);
            if (isPrecious(draw)) {
                dropped.setUnlimitedLifetime();
            }
            left -= size;
        }
        level.playSound(null, ball, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.4F, 0.8F);
        if (draw.rare()) {
            cheer(level, ball);
            Show.notice(level.getServer().getPlayerList().getPlayers(), new ItemStack(item), item.getDescription());
        }
    }

    /**
     * Objet qui ne doit pas s'effacer au bout de 5 minutes : rare, ou nécessaire pour avancer (yeux, machine de soin).
     * Avec un inventaire plein, il reste par terre et on ne le voit pas toujours. Les blocs, eux, s'effacent.
     */
    static boolean isPrecious(Draw draw) {
        return draw.rare() || draw.kind() == Draw.Kind.ITEM
                && LuckyConfig.get().guarantees.stream().anyMatch(guarantee -> guarantee.value.equals(draw.value()));
    }

    /** Lâche un objet juste au-dessus de la Ball. Sans élan de côté, il retombe dessus et pas dans le vide. */
    static ItemEntity pop(ServerLevel level, BlockPos ball, ItemStack stack, double speedX, double speedZ) {
        ItemEntity entity = new ItemEntity(level, ball.getX() + 0.5, ball.getY() + 1.1, ball.getZ() + 0.5, stack, speedX, 0.25, speedZ);
        level.addFreshEntity(entity);
        return entity;
    }

    /** @return le Pokémon sauvage apparu, ou {@code null} si le monde l'a refusé */
    static PokemonEntity spawnPokemon(ServerLevel level, BlockPos ball, Draw draw) {
        PokemonProperties properties = PokemonProperties.Companion.parse("species=" + draw.value() + " level=" + draw.level());
        if (draw.shiny()) {
            properties.setShiny(true);
        }
        PokemonEntity entity = properties.createEntity(level, null);
        Vec3 pos = spawnSpot(level, ball);
        entity.moveTo(pos.x, pos.y, pos.z, level.getRandom().nextFloat() * 360F, 0F);
        if (draw.rare()) {
            entity.setPersistenceRequired(); // un légendaire ne disparaît pas pendant qu'on fabrique des Balls
        }
        if (!level.addFreshEntity(entity)) {
            CobblemonLuckySkyblock.LOGGER.warn("Pokémon refusé par le monde : {}", draw);
            return null;
        }
        level.playSound(null, ball, draw.shiny() ? CobblemonSounds.POKE_BALL_SHINY_SEND_OUT : CobblemonSounds.POKE_BALL_SEND_OUT,
                SoundSource.NEUTRAL, 1F, 1F);
        if (draw.rare()) {
            cheer(level, ball);
            Show.notice(level.getServer().getPlayerList().getPlayers(), draw.shiny() ? NoticePayload.SPARKLE : NoticePayload.BALL, Component.translatable(draw.shiny()
                    ? "ball.cobblemonluckyskyblock.rare_shiny" : "ball.cobblemonluckyskyblock.rare_pokemon",
                    entity.getPokemon().getSpecies().getTranslatedName(), draw.level()));
        }
        return entity;
    }

    /** Un endroit libre sur l'île, si possible loin des joueurs ; sinon le dessus de la Ball. */
    private static Vec3 spawnSpot(ServerLevel level, BlockPos ball) {
        List<Vec3> spots = new ArrayList<>();
        for (BlockPos ground : BlockPos.betweenClosed(ball.offset(-SPAWN_RADIUS, -2, -SPAWN_RADIUS), ball.offset(SPAWN_RADIUS, 2, SPAWN_RADIUS))) {
            if (level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)
                    && level.getBlockState(ground.above()).getCollisionShape(level, ground.above()).isEmpty()
                    && level.getBlockState(ground.above(2)).getCollisionShape(level, ground.above(2)).isEmpty()
                    && level.getEntitiesOfClass(Player.class, new AABB(ground.above()).inflate(0.5)).isEmpty()) {
                spots.add(Vec3.atBottomCenterOf(ground.above()));
            }
        }
        return spots.isEmpty() ? Vec3.atBottomCenterOf(ball.above()) : spots.get(LuckyDraws.random().nextInt(spots.size()));
    }

    /** Petit son de réussite, pour tout ce qui sort de l'ordinaire. */
    static void cheer(ServerLevel level, BlockPos ball) {
        level.playSound(null, ball, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.8F, 1F);
    }
}
