package com.arematics.advancedchat.gametest;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Builds the spawn of an invented server on a floating island. Positions are relative to the middle of its square. */
class ShowcaseWorld {

    static final BlockPos MIDDLE = new BlockPos(704, 150, 608);
    /** Commands that let somebody stand around. The first ones are those who write in the chat. */
    static final List<String> PLAYERS = List.of(
            player(1, "Mia", -5.5, 18, -80, "elytra"),
            player(2, "Ben", -21.5, -8, -90, "oak_log"),
            player(3, "Lena", -2.5, 17.5, 70, "ender_eye"),
            player(4, "Tom", -4, 20, 170, "diamond_sword"),
            player(5, "Finn", -17.5, -6, 80, "emerald"),
            player(6, "Sara", -22.5, 2, -90, "enchanted_book"),
            player(7, "Nora", -17, -10, 70, "wheat"),
            player(8, "Paul", -18, 3, 100, "gold_ingot"),
            player(9, "Emil", 17.5, -7, -80, "book"),
            player(10, "Zoe", 21.5, -8, 90, "lapis_lazuli"),
            player(11, "Jan", 18, 1, -100, "iron_axe"),
            player(12, "Lily", -18, 10, 150, "pink_tulip"),
            player(13, "Max", -16, 9, 20, "bread"),
            player(14, "Ida", 6, -9, 40, "fishing_rod"),
            player(15, "Leo", 4, -11, -50, "compass"),
            player(16, "Nele", -5, -15, 10, "map")
    );

    private static final int RADIUS = 36;
    private static final int SQUARE = 16;
    // Nothing else is told about the new blocks, otherwise lamps and flowers could fall off
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    private final ServerLevel level;
    private final Random random = new Random(26);
    private final Map<String, BlockState> states = new HashMap<>();

    ShowcaseWorld(ServerLevel level) {
        this.level = level;
    }

    /** A name with an id needs no account, the game then picks one of its own skins. */
    private static String player(int id, String name, double x, double z, int yaw, String item) {
        return ("summon mannequin %s %d %s {CustomName:%s,CustomNameVisible:1b,hide_description:1b,immovable:1b,"
                + "Rotation:[%df,0f],equipment:{mainhand:{id:%s}},"
                + "profile:{name:%s,id:[I;0,0,0,%d],properties:[]}}").formatted(
                        MIDDLE.getX() + .5 + x, MIDDLE.getY() + 1, MIDDLE.getZ() + .5 + z, name, yaw, item, name, id
                );
    }

    void build() {
        buildIsland();
        buildSquare();
        buildFountain();
        buildGate(0, 25);
        buildStall(-21, -8, 1, "red", List.of("melon", "pumpkin", "hay_block"));
        buildStall(-22, 2, 1, "yellow", List.of("composter", "hay_block", "melon"));
        buildStall(21, -8, -1, "light_blue", List.of("bookshelf", "chiseled_bookshelf", "bookshelf"));
        buildStall(22, 2, -1, "lime", List.of("oak_log", "birch_log", "cherry_log"));
        buildHouse(-21, 17, "white_terracotta", "dark_oak");
        buildHouse(21, 17, "light_gray_terracotta", "spruce");
        int[][] trees = {{-30, 8}, {30, 8}, {-12, 29}, {12, 29}, {-28, -13}, {28, -14}, {-17, -25}, {18, -25}, {0, 33}};
        for (int[] tree : trees) buildTree(tree[0], tree[1]);
        buildLamps();
    }

    private void buildIsland() {
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                double angle = Math.atan2(z, x);
                double edge = RADIUS - 3 + 2 * Math.sin(angle * 5) + Math.sin(angle * 11 + 1);
                double distance = Math.hypot(x, z);
                if (distance > edge) continue;

                double inside = 1 - distance / edge;
                int depth = (int) (3 + inside * 26 + Math.sin(x * .7) * 2 + Math.cos(z * .6) * 2);
                for (int y = 0; y < depth; y++) set(x, -y, z, ground(y));
                if (distance > SQUARE + 1) plant(x, z);
            }
        }
    }

    private String ground(int depth) {
        if (depth == 0) return "grass_block";
        if (depth < 4) return "dirt";
        return random.nextInt(5) == 0 ? "andesite" : "stone";
    }

    private void plant(int x, int z) {
        switch (random.nextInt(16)) {
            case 0, 1 -> set(x, 1, z, "pink_petals[flower_amount=4]");
            case 2 -> set(x, 1, z, "short_grass");
            case 3 -> set(x, 1, z, random.nextBoolean() ? "pink_tulip" : "oxeye_daisy");
            default -> { }
        }
    }

    private void buildSquare() {
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                double distance = Math.hypot(x, z);
                boolean path = Math.abs(x) <= 2 && z < 23 && distance < RADIUS - 5;
                if (distance > SQUARE + .5 && !path) continue;

                boolean ring = Math.abs(distance - SQUARE) < .6 || Math.abs(distance - 9) < .6;
                boolean star = Math.abs(x) == Math.abs(z) || x == 0 || z == 0;
                clear(x, z);
                if (ring) {
                    set(x, 0, z, "polished_deepslate");
                } else if (star && distance < 9) {
                    set(x, 0, z, "smooth_quartz");
                } else {
                    set(x, 0, z, pick("stone_bricks", "stone_bricks", "polished_andesite", "andesite"));
                }
            }
        }
    }

    private void buildFountain() {
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                double distance = Math.hypot(x, z);
                if (distance > 5.3) continue;

                boolean rim = distance > 4.2;
                set(x, 0, z, rim ? "smooth_quartz" : "sea_lantern");
                set(x, 1, z, rim ? "smooth_quartz" : "water");
                if (rim) set(x, 2, z, "smooth_quartz_slab");
            }
        }
        for (int y = 1; y <= 5; y++) set(0, y, 0, y == 5 ? "chiseled_quartz_block" : "quartz_pillar");
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                double distance = Math.hypot(x, z);
                if (distance > 2.3) continue;

                set(x, 4, z, "smooth_quartz");
                if (distance > 1.5) {
                    set(x, 5, z, "smooth_quartz_slab");
                } else if (distance > 0) {
                    set(x, 5, z, "water");
                }
            }
        }
        set(0, 6, 0, "sea_lantern");
        set(0, 7, 0, "smooth_quartz_slab");
        for (int[] side : new int[][] {{3, 0}, {-3, 0}, {0, 3}, {0, -3}}) {
            for (int y = 2; y <= 4; y++) set(side[0], y, side[1], "water[level=8]");
        }
    }

    /** Two towers with a portal between them. */
    private void buildGate(int x, int z) {
        buildTower(x - 7, z);
        buildTower(x + 7, z);
        for (int a = -5; a <= 5; a++) {
            int top = 11 - (int) Math.round(a * a / 6.0);
            for (int y = 1; y <= top + 2; y++) {
                if (y < top) {
                    if (Math.abs(a) < 5) set(x + a, y, z, "nether_portal[axis=x]");
                    continue;
                }
                for (int b = -1; b <= 1; b++) set(x + a, y, z + b, "deepslate_bricks");
            }
            for (int b = -2; b <= 2; b++) set(x + a, 0, z + b, "polished_deepslate");
        }
    }

    private void buildTower(int x, int z) {
        for (int y = 0; y <= 15; y++) {
            boolean wide = y == 0 || y == 12 || y == 15;
            for (int a = -2; a <= 2; a++) {
                for (int b = -2; b <= 2; b++) {
                    boolean corner = Math.abs(a) == 2 && Math.abs(b) == 2;
                    boolean middle = Math.abs(a) < 2 && Math.abs(b) < 2;
                    if (!wide && !corner && !middle) continue;
                    set(x + a, y, z + b, corner ? "polished_deepslate" : pick(
                            "deepslate_bricks", "deepslate_bricks", "deepslate_tiles", "cracked_deepslate_bricks"
                    ));
                }
            }
        }
        for (int step = 0; step <= 3; step++) {
            for (int a = -3 + step; a <= 3 - step; a++) {
                for (int b = -3 + step; b <= 3 - step; b++) {
                    for (int y = 16 + step * 2; y <= 17 + step * 2; y++) set(x + a, y, z + b, "purpur_block");
                }
            }
        }
        set(x, 24, z, "lightning_rod");
        for (int y : new int[] {5, 9}) set(x, y, z - 1, "pearlescent_froglight");
    }

    /** @param front 1 or -1, the side of the counter */
    private void buildStall(int x, int z, int front, String color, List<String> goods) {
        for (int a = -2; a <= 2; a++) {
            for (int b = -3; b <= 3; b++) {
                clear(x + a, z + b);
                set(x + a, 0, z + b, "spruce_planks");
                boolean post = Math.abs(a) == 2 && Math.abs(b) == 3;
                for (int y = 1; post && y <= 4; y++) set(x + a, y, z + b, "spruce_fence");
            }
        }
        for (int b = -2; b <= 2; b++) {
            set(x + front, 1, z + b, "barrel[facing=up]");
            if (b % 2 == 0) set(x + front, 2, z + b, goods.get((b + 2) / 2));
            set(x - 2 * front, 1, z + b, goods.get(Math.abs(b) % goods.size()));
        }
        for (int a = -3; a <= 3; a++) {
            int height = a * front == 3 ? 4 : a * front < 0 ? 6 : 5;
            for (int b = -4; b <= 4; b++) {
                set(x + a, height, z + b, Math.floorMod(b, 2) == 0 ? color + "_wool" : "white_wool");
            }
        }
        for (int b : new int[] {-2, 2}) {
            set(x, 5, z + b, color + "_wool");
            set(x, 4, z + b, "lantern[hanging=true]");
        }
    }

    private void buildHouse(int x, int z, String wall, String wood) {
        for (int a = -5; a <= 5; a++) {
            for (int b = -4; b <= 4; b++) {
                clear(x + a, z + b);
                set(x + a, 0, z + b, "cobblestone");
                for (int y = 1; y <= 5; y++) set(x + a, y, z + b, housePart(a, y, b, wall, wood));
            }
        }
        for (int step = 0; step <= 5; step++) {
            for (int a = -6; a <= 6; a++) {
                set(x + a, 5 + step, z - 5 + step, wood + "_stairs[facing=south]");
                set(x + a, 5 + step, z + 5 - step, wood + "_stairs[facing=north]");
                if (step == 5) set(x + a, 5 + step, z, wood + "_planks");
                for (int b = step - 4; Math.abs(a) == 5 && step > 0 && b <= 4 - step; b++) {
                    set(x + a, 5 + step, z + b, b == 0 && step == 2 ? "glass" : wall);
                }
            }
        }
        for (int y = 6; y <= 12; y++) set(x - 3, y, z + 2, "bricks");
        set(x - 3, 13, z + 2, "campfire");
        for (int b : new int[] {-2, 2}) set(x, 4, z + b, "lantern[hanging=true]");
        set(x, 1, z - 4, wood + "_door[facing=south,half=lower]");
        set(x, 2, z - 4, wood + "_door[facing=south,half=upper]");
        for (int a : new int[] {-1, 1}) {
            for (int y = 1; y <= 2; y++) set(x + a, y, z - 5, "spruce_fence");
            set(x + a, 3, z - 5, "lantern");
            set(x + a * 3, 1, z - 5, "flowering_azalea");
        }
        for (int step = 5; step <= 7; step++) set(x, 0, z - step, "stone_bricks");
    }

    private String housePart(int a, int y, int b, String wall, String wood) {
        boolean side = Math.abs(a) == 5;
        boolean front = Math.abs(b) == 4;
        if (side && front) return wood + "_log";
        if (y == 5) return wood + "_planks";
        if (!side && !front) return "air";
        if (y == 1) return pick("cobblestone", "mossy_cobblestone", "stone_bricks");
        boolean window = side ? Math.abs(b) == 2 || b == 0 : Math.abs(a) == 2 || Math.abs(a) == 3;
        return window && y > 2 ? "glass" : wall;
    }

    private void buildTree(int x, int z) {
        int height = 6 + random.nextInt(3);
        for (int a = -5; a <= 5; a++) {
            for (int b = -5; b <= 5; b++) {
                for (int y = -2; y <= 3; y++) {
                    double distance = Math.sqrt(a * a / 22.0 + b * b / 22.0 + y * y / 7.0);
                    if (distance < 1 + random.nextDouble() * .12) {
                        set(x + a, height + y, z + b, "cherry_leaves[persistent=true]");
                    }
                }
            }
        }
        for (int y = 0; y < height; y++) set(x, y, z, "cherry_log");
    }

    private void buildLamps() {
        for (int index = 0; index < 8; index++) {
            double angle = Math.PI / 8 + index * Math.PI / 4;
            int x = (int) Math.round(Math.cos(angle) * 14);
            int z = (int) Math.round(Math.sin(angle) * 14);
            set(x, 1, z, "polished_deepslate_wall");
            for (int y = 2; y <= 4; y++) set(x, y, z, "dark_oak_fence");
            set(x, 5, z, "dark_oak_planks");
            for (int side : new int[] {-1, 1}) {
                set(x + side, 5, z, "dark_oak_slab[type=top]");
                set(x + side, 4, z, "lantern[hanging=true]");
            }
        }
    }

    private void clear(int x, int z) {
        for (int y = 1; y <= 3; y++) set(x, y, z, "air");
    }

    private String pick(String... blocks) {
        return blocks[random.nextInt(blocks.length)];
    }

    private void set(int x, int y, int z, String block) {
        level.setBlock(MIDDLE.offset(x, y, z), states.computeIfAbsent(block, this::parse), QUIET);
    }

    private BlockState parse(String block) {
        try {
            return BlockStateParser.parseForBlock(level.holderLookup(Registries.BLOCK), block, false).blockState();
        } catch (CommandSyntaxException exception) {
            throw new IllegalArgumentException(block, exception);
        }
    }

}
