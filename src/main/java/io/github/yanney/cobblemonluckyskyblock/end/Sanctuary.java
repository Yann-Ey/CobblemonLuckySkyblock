package io.github.yanney.cobblemonluckyskyblock.end;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Plan du sanctuaire de Giratina, façon Monde Distorsion et Colonnes Lances. Ne pose rien : calcule les blocs.
 *
 * <p>Minecraft dépose toujours le joueur au même endroit de l'End, en x = 100. On construit autour de ça : une allée
 * de colonnes blanches va vers l'ouest jusqu'à l'arène ronde (centre 0, 0), puis à l'anneau géant qui deviendra
 * le portail de la Ligue. Autour flottent des îles penchées, le cristal bleu de Dialga et la perle rose de Palkia.</p>
 */
public final class Sanctuary {
    /** Hauteur du sol : celle de la plateforme d'obsidienne posée par Minecraft. */
    public static final int FLOOR_Y = 48;
    public static final int ARENA_RADIUS = 22;
    /** Centre de l'anneau-portail, debout, face au joueur qui arrive. */
    public static final BlockPos RING_CENTER = new BlockPos(-30, FLOOR_Y + 11, 0);
    /** Rayon de l'ouverture de l'anneau. */
    public static final int RING_RADIUS = 8;

    private static final int WALKWAY_END = 97;

    private final Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
    /** Graine fixe : le même décor dans toutes les parties, donc celui qu'on a vérifié. */
    private final RandomSource random = RandomSource.create(487);

    private Sanctuary() {}

    /** @return tous les blocs du décor, avec leur position dans le monde */
    public static Map<BlockPos, BlockState> plan() {
        Sanctuary sanctuary = new Sanctuary();
        sanctuary.islands();
        sanctuary.arena();
        sanctuary.walkway();
        sanctuary.ring();
        sanctuary.crystal(new BlockPos(-8, FLOOR_Y + 20, -42));
        sanctuary.pearl(new BlockPos(-8, FLOOR_Y + 20, 42));
        return sanctuary.blocks;
    }

    private void set(int x, int y, int z, Block block) {
        set(x, y, z, block.defaultBlockState());
    }

    private void set(int x, int y, int z, BlockState state) {
        blocks.put(new BlockPos(x, y, z), state);
    }

    private Block pick(Block... choices) {
        return choices[random.nextInt(choices.length)];
    }

    /** Roche sombre des îles. */
    private Block rock() {
        return pick(Blocks.DEEPSLATE, Blocks.DEEPSLATE, Blocks.COBBLED_DEEPSLATE, Blocks.TUFF, Blocks.BLACKSTONE);
    }

    private void arena() {
        for (int x = -ARENA_RADIUS; x <= ARENA_RADIUS; x++) {
            for (int z = -ARENA_RADIUS; z <= ARENA_RADIUS; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > ARENA_RADIUS + 0.4) {
                    continue;
                }
                set(x, FLOOR_Y, z, arenaFloor(x, z, d));
                // Dessous en pointe, irrégulier : une île arrachée, pas un disque.
                double edge = 1 - d / ARENA_RADIUS;
                int depth = 2 + (int) (18 * Math.pow(edge, 0.8) + random.nextInt(3));
                for (int dy = 1; dy <= depth; dy++) {
                    set(x, FLOOR_Y - dy, z, rock());
                }
                if (d > ARENA_RADIUS - 0.6 && Math.abs(z) > 3) {
                    set(x, FLOOR_Y + 1, z, Blocks.POLISHED_BLACKSTONE_BRICK_WALL);
                }
            }
        }
        for (int i = 0; i < 12; i++) {
            if (i % 6 == 0) {
                continue; // rien entre l'allée et l'anneau : on doit voir Giratina et le portail en arrivant
            }
            double angle = Math.PI * 2 * i / 12;
            int x = (int) Math.round(Math.cos(angle) * (ARENA_RADIUS - 3));
            int z = (int) Math.round(Math.sin(angle) * (ARENA_RADIUS - 3));
            column(x, z, 9 + random.nextInt(8), i % 4 == 1);
        }
    }

    /** Sol en anneaux : pierre sombre, cercle d'or, six rayons rouges comme les pattes de Giratina. */
    private Block arenaFloor(int x, int z, double d) {
        if (d < 2.5) {
            return Blocks.CRYING_OBSIDIAN;
        }
        if (d >= 4 && d < 5 || d >= 14 && d < 15) {
            return Blocks.GOLD_BLOCK;
        }
        if (d >= 5 && d < 14) {
            double sector = Math.toRadians(60);
            double offset = Math.abs(Math.IEEEremainder(Math.atan2(z, x) - sector / 2, sector));
            if (offset * d < 1.1 * (1 - (d - 5) / 10)) {
                return Blocks.RED_NETHER_BRICKS;
            }
        }
        if (d > ARENA_RADIUS - 1.5) {
            return Blocks.POLISHED_BLACKSTONE_BRICKS;
        }
        return pick(Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_TILES, Blocks.CRACKED_DEEPSLATE_TILES, Blocks.POLISHED_DEEPSLATE);
    }

    /** Colonne Lance : fût de quartz, socle et chapiteau larges. Cassée : pas de chapiteau, sommet irrégulier. */
    private void column(int x, int z, int height, boolean broken) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                boolean corner = dx != 0 && dz != 0;
                set(x + dx, FLOOR_Y + 1, z + dz, Blocks.CHISELED_QUARTZ_BLOCK);
                int top = broken ? height - 3 - random.nextInt(3) : height;
                for (int dy = 2; dy <= top && !corner; dy++) {
                    set(x + dx, FLOOR_Y + dy, z + dz, Blocks.QUARTZ_PILLAR);
                }
                if (!broken) {
                    set(x + dx, FLOOR_Y + height + 1, z + dz, Blocks.CHISELED_QUARTZ_BLOCK);
                }
            }
        }
        if (!broken) {
            set(x, FLOOR_Y + height + 2, z, Blocks.END_ROD);
        }
    }

    /** L'allée, large de 7 et praticable d'un bout à l'autre ; seuls ses bords sont rongés. */
    private void walkway() {
        for (int x = ARENA_RADIUS; x <= WALKWAY_END; x++) {
            for (int z = -4; z <= 4; z++) {
                int side = Math.abs(z);
                if (side == 4 && random.nextInt(3) != 0) {
                    continue;
                }
                Block floor = side == 0 ? (x % 6 == 0 ? Blocks.GOLD_BLOCK : Blocks.POLISHED_BLACKSTONE)
                        : side == 3 ? Blocks.QUARTZ_BRICKS : pick(Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_TILES, Blocks.CRACKED_DEEPSLATE_TILES);
                set(x, FLOOR_Y, z, floor);
                for (int dy = 1; dy <= 3 - side / 2 + random.nextInt(3); dy++) {
                    set(x, FLOOR_Y - dy, z, rock());
                }
            }
        }
        for (int x = 32; x < WALKWAY_END - 8; x += 12) {
            for (int side : new int[]{-1, 1}) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int z = 4; z <= 6; z++) {
                        set(x + dx, FLOOR_Y, side * z, Blocks.QUARTZ_BRICKS);
                        set(x + dx, FLOOR_Y - 1, side * z, rock());
                    }
                }
                column(x, side * 5, 7 + random.nextInt(5), random.nextInt(4) == 0);
            }
        }
    }

    /** L'anneau de Giratina : obsidienne et or, six griffes rouges et noires. */
    private void ring() {
        int cx = RING_CENTER.getX();
        int cy = RING_CENTER.getY();
        for (int y = -RING_RADIUS - 10; y <= RING_RADIUS + 10; y++) {
            for (int z = -RING_RADIUS - 10; z <= RING_RADIUS + 10; z++) {
                double d = Math.sqrt(y * y + z * z);
                double sector = Math.toRadians(60);
                double offset = Math.abs(Math.IEEEremainder(Math.atan2(y, z), sector)) * d;
                for (int x = -1; x <= 1; x++) {
                    if (d >= RING_RADIUS + 0.5 && d < RING_RADIUS + 3.5) {
                        boolean gold = d < RING_RADIUS + 1.5;
                        if (gold && x != 0 || !gold) {
                            set(cx + x, cy + y, z, gold ? Blocks.GOLD_BLOCK : pick(Blocks.OBSIDIAN, Blocks.OBSIDIAN, Blocks.CRYING_OBSIDIAN));
                        } else {
                            set(cx, cy + y, z, Blocks.OBSIDIAN);
                        }
                    } else if (x == 0 && d >= RING_RADIUS + 3.5 && offset < 2.2 * (1 - (d - RING_RADIUS - 3.5) / 6.5)) {
                        set(cx, cy + y, z, d > RING_RADIUS + 7.5 ? Blocks.REDSTONE_BLOCK : Blocks.RED_NETHER_BRICKS);
                    }
                }
            }
        }
        // Parvis entre l'arène et l'anneau, en escalier jusqu'au bas de l'ouverture.
        int sill = cy - RING_RADIUS - 1;
        for (int x = cx - 3; x <= -ARENA_RADIUS; x++) {
            for (int z = -7; z <= 7; z++) {
                int top = Math.min(sill, FLOOR_Y + Math.max(0, -ARENA_RADIUS - x));
                for (int y = FLOOR_Y - 4 - random.nextInt(3) + Math.abs(z) / 3; y <= top; y++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (y == top) {
                        blocks.put(pos, (Math.abs(z) == 7 ? Blocks.QUARTZ_BRICKS : Blocks.DEEPSLATE_TILES).defaultBlockState());
                    } else {
                        blocks.put(pos, rock().defaultBlockState());
                    }
                }
            }
        }
    }

    /** Le Diamant de Dialga : grand cristal bleu taillé en octaèdre. */
    private void crystal(BlockPos c) {
        for (int y = -11; y <= 11; y++) {
            double half = 6.5 * (1 - Math.abs(y) / 11.5);
            for (int x = -7; x <= 7; x++) {
                for (int z = -7; z <= 7; z++) {
                    double d = Math.abs(x) + Math.abs(z);
                    if (d <= half) {
                        Block block = d <= half - 2 ? Blocks.SEA_LANTERN : pick(Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.DIAMOND_BLOCK, Blocks.BLUE_STAINED_GLASS);
                        set(c.getX() + x, c.getY() + y, c.getZ() + z, block);
                    }
                }
            }
        }
        orbit(c, Blocks.POLISHED_DEEPSLATE, Blocks.DIAMOND_BLOCK);
    }

    /** La Perle de Palkia : sphère rose lumineuse. */
    private void pearl(BlockPos c) {
        for (int x = -7; x <= 7; x++) {
            for (int y = -7; y <= 7; y++) {
                for (int z = -7; z <= 7; z++) {
                    double d = Math.sqrt(x * x + y * y + z * z);
                    if (d <= 6.4) {
                        Block block = d <= 4.5 ? Blocks.PEARLESCENT_FROGLIGHT : pick(Blocks.PINK_STAINED_GLASS, Blocks.PINK_STAINED_GLASS, Blocks.MAGENTA_STAINED_GLASS, Blocks.WHITE_STAINED_GLASS);
                        set(c.getX() + x, c.getY() + y, c.getZ() + z, block);
                    }
                }
            }
        }
        orbit(c, Blocks.POLISHED_DEEPSLATE, Blocks.PEARLESCENT_FROGLIGHT);
    }

    /** Anneau de pierre penché, brisé, qui tourne autour d'un joyau. */
    private void orbit(BlockPos c, Block stone, Block light) {
        for (int i = 0; i < 360; i++) {
            if (i % 90 > 72) {
                continue;
            }
            double a = Math.toRadians(i);
            double x = Math.cos(a) * 12;
            double z = Math.sin(a) * 12;
            set(c.getX() + (int) Math.round(x), c.getY() + (int) Math.round(x * 0.45), c.getZ() + (int) Math.round(z),
                    i % 90 == 36 ? light : stone);
        }
    }

    /** Îles du Monde Distorsion : chacune a son propre « haut », certaines sont debout ou à l'envers. */
    private void islands() {
        int[][] spots = {{62, 6, -30}, {44, 24, 32}, {76, 30, 20}, {20, 34, -34}, {-36, 34, -26}, {-44, 6, 26},
                {-58, 26, 4}, {8, -26, 34}, {40, -22, -24}, {84, -12, 28}, {-26, -24, -30}, {26, 48, 8}};
        Direction[] ups = {Direction.UP, Direction.NORTH, Direction.DOWN, Direction.SOUTH, Direction.DOWN, Direction.UP,
                Direction.EAST, Direction.UP, Direction.SOUTH, Direction.NORTH, Direction.UP, Direction.DOWN};
        for (int i = 0; i < spots.length; i++) {
            island(new BlockPos(spots[i][0], FLOOR_Y + spots[i][1], spots[i][2]), ups[i], 5 + random.nextInt(4));
        }
    }

    private void island(BlockPos c, Direction up, int radius) {
        Direction side = up.getAxis() == Direction.Axis.Y ? Direction.EAST : Direction.UP;
        Direction front = up.getAxis() == Direction.Axis.Z ? Direction.EAST : up.getAxis() == Direction.Axis.X ? Direction.SOUTH : Direction.SOUTH;
        for (int a = -radius; a <= radius; a++) {
            for (int b = -radius; b <= radius; b++) {
                double d = Math.sqrt(a * a + b * b) / radius;
                if (d > 1) {
                    continue;
                }
                BlockPos top = c.relative(side, a).relative(front, b);
                blocks.put(top, pick(Blocks.WARPED_NYLIUM, Blocks.WARPED_NYLIUM, Blocks.WARPED_WART_BLOCK).defaultBlockState());
                int depth = 1 + (int) ((1 - d) * radius * 1.3) + random.nextInt(2);
                for (int k = 1; k <= depth; k++) {
                    blocks.put(top.relative(up, -k), rock().defaultBlockState());
                }
            }
        }
        // Un arbre qui pousse vers le « haut » de l'île.
        int height = 4 + random.nextInt(3);
        for (int k = 1; k <= height; k++) {
            blocks.put(c.relative(up, k), Blocks.CHERRY_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, up.getAxis()));
        }
        BlockPos crown = c.relative(up, height);
        for (int x = -3; x <= 3; x++) {
            for (int y = -3; y <= 3; y++) {
                for (int z = -3; z <= 3; z++) {
                    BlockPos leaf = crown.offset(x, y, z);
                    if (x * x + y * y + z * z <= 8 + random.nextInt(3) && !blocks.containsKey(leaf)) {
                        blocks.put(leaf, Blocks.CHERRY_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
                    }
                }
            }
        }
    }
}
