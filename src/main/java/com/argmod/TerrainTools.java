package com.argmod;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Rewrites already-generated terrain around a point. Every operation can be undone once. */
public final class TerrainTools {
    public enum Preset {
        FLAT, HILLS, CRATER, SPIKES, DEAD, ABYSS, CORRUPT, CLEAR;
        public final String id = name().toLowerCase();
        public static Preset byId(String s) {
            for (Preset p : values()) if (p.id.equalsIgnoreCase(s)) return p;
            return null;
        }
    }

    private static final Map<BlockPos, BlockState> UNDO = new LinkedHashMap<>();
    private static ServerLevel undoLevel;

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    public static int apply(ServerLevel l, BlockPos c, int r, Preset p) {
        UNDO.clear();
        undoLevel = l;
        RandomSource rnd = l.getRandom();
        int changed = 0;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double d2 = dx * dx + dz * dz;
                if (d2 > (double) r * r) continue;
                int x = c.getX() + dx, z = c.getZ() + dz;
                if (!l.hasChunk(x >> 4, z >> 4)) continue;
                double f = 1.0 - Math.sqrt(d2) / r; // 1 at centre, 0 at the edge
                int top = l.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
                int g = groundY(l, x, z, top);
                changed += column(l, p, x, z, top, g, f, c, rnd);
            }
        }
        return changed;
    }

    public static int undo() {
        if (undoLevel == null || UNDO.isEmpty()) return -1;
        int n = 0;
        for (Map.Entry<BlockPos, BlockState> e : UNDO.entrySet()) {
            undoLevel.setBlock(e.getKey(), e.getValue(), Block.UPDATE_CLIENTS);
            n++;
        }
        UNDO.clear();
        return n;
    }

    private static int column(ServerLevel l, Preset p, int x, int z, int top, int g,
                              double f, BlockPos c, RandomSource rnd) {
        int n = 0;
        switch (p) {
            case FLAT -> n += reshape(l, x, z, g, top, c.getY() - 1,
                    Blocks.GRASS_BLOCK.defaultBlockState(), Blocks.DIRT.defaultBlockState());
            case HILLS -> {
                double noise = Math.sin(x * 0.06) * Math.cos(z * 0.045) * 0.6 + Math.sin((x + z) * 0.11) * 0.4;
                int delta = (int) Math.round(noise * 14 * Math.min(1.0, f * 2.5));
                n += reshape(l, x, z, g, top, g + delta,
                        Blocks.GRASS_BLOCK.defaultBlockState(), Blocks.DIRT.defaultBlockState());
            }
            case CRATER -> {
                int depth = (int) (18 * Math.pow(f, 1.2));
                if (depth > 0) {
                    BlockState surf = f > 0.75 ? Blocks.BLACKSTONE.defaultBlockState()
                            : Blocks.COARSE_DIRT.defaultBlockState();
                    n += reshape(l, x, z, g, top, g - depth, surf, Blocks.DIRT.defaultBlockState());
                }
            }
            case SPIKES -> {
                if (rnd.nextInt(70) == 0) {
                    int h = 6 + rnd.nextInt(20);
                    BlockState s = rnd.nextBoolean() ? Blocks.DEEPSLATE.defaultBlockState()
                            : Blocks.BLACKSTONE.defaultBlockState();
                    for (int i = 1; i <= h; i++) n += set(l, x, g + i, z, s) ? 1 : 0;
                }
            }
            case ABYSS -> {
                if (f > 0.5) {
                    int bottom = Math.max(l.getMinY() + 6, top - 70);
                    for (int y = top; y >= bottom; y--) n += set(l, x, y, z, AIR) ? 1 : 0;
                }
            }
            case CLEAR -> n += strip(l, x, z, g, top, rnd, false);
            case DEAD -> {
                n += strip(l, x, z, g, top, rnd, true);
                if (l.getBlockState(new BlockPos(x, g, z)).is(Blocks.GRASS_BLOCK))
                    n += set(l, x, g, z, Blocks.COARSE_DIRT.defaultBlockState()) ? 1 : 0;
            }
            case CORRUPT -> {
                n += strip(l, x, z, g, top, rnd, false);
                for (int y = g; y >= g - 3; y--) {
                    BlockState s = l.getBlockState(new BlockPos(x, y, z));
                    if (s.is(Blocks.GRASS_BLOCK))
                        n += set(l, x, y, z, rnd.nextInt(10) < 4 ? Blocks.SCULK.defaultBlockState()
                                : Blocks.COARSE_DIRT.defaultBlockState()) ? 1 : 0;
                    else if (s.is(BlockTags.DIRT) || s.is(BlockTags.BASE_STONE_OVERWORLD))
                        n += set(l, x, y, z, Blocks.DEEPSLATE.defaultBlockState()) ? 1 : 0;
                }
            }
        }
        return n;
    }

    /** Removes leaves, flowers and grass above ground; optionally leaves a few dead bushes. */
    private static int strip(ServerLevel l, int x, int z, int g, int top, RandomSource rnd, boolean deadBushes) {
        int n = 0;
        for (int y = g + 1; y <= top; y++) {
            BlockState s = l.getBlockState(new BlockPos(x, y, z));
            if (s.isAir() || !s.getFluidState().isEmpty()) continue;
            if (s.is(BlockTags.LEAVES) || s.is(BlockTags.FLOWERS) || s.is(BlockTags.REPLACEABLE)
                    || (!deadBushes && s.is(BlockTags.LOGS))) {
                n += set(l, x, y, z, AIR) ? 1 : 0;
            }
        }
        if (deadBushes && rnd.nextInt(12) == 0)
            n += set(l, x, g + 1, z, Blocks.DEAD_BUSH.defaultBlockState()) ? 1 : 0;
        return n;
    }

    /** Moves the ground of one column from g to ng. */
    private static int reshape(ServerLevel l, int x, int z, int g, int top, int ng,
                               BlockState surface, BlockState filler) {
        int n = 0;
        if (ng < g) {
            for (int y = ng + 1; y <= top; y++) {
                BlockState s = l.getBlockState(new BlockPos(x, y, z));
                if (s.isAir() || !s.getFluidState().isEmpty()) continue;
                n += set(l, x, y, z, AIR) ? 1 : 0;
            }
        } else if (ng > g) {
            for (int y = g + 1; y < ng; y++) n += set(l, x, y, z, filler) ? 1 : 0;
        }
        n += set(l, x, ng, z, surface) ? 1 : 0;
        return n;
    }

    private static int groundY(ServerLevel l, int x, int z, int top) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int y = top; y > l.getMinY(); y--) {
            m.set(x, y, z);
            BlockState s = l.getBlockState(m);
            if (s.isAir() || !s.getFluidState().isEmpty() || s.is(BlockTags.LEAVES)
                    || s.is(BlockTags.LOGS) || s.is(BlockTags.FLOWERS) || s.is(BlockTags.REPLACEABLE)) continue;
            return y;
        }
        return l.getMinY();
    }

    private static boolean set(ServerLevel l, int x, int y, int z, BlockState s) {
        BlockPos pos = new BlockPos(x, y, z);
        BlockState old = l.getBlockState(pos);
        if (old == s) return false;
        UNDO.putIfAbsent(pos, old);
        l.setBlock(pos, s, Block.UPDATE_CLIENTS);
        return true;
    }
}
