package dev.probablyekho.pbcore.worldgen;

import dev.probablyekho.pbcore.probablyBetaCore;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.*;

public class WizardMountainChunkHook {
    private static final Deque<ChunkPos> QUEUE = new ArrayDeque<>();

    @SubscribeEvent
    public void onChunkLoad(ChunkEvent.Load event) {
        if (event.isNewChunk() && event.getLevel() instanceof ServerLevel serverLevel && serverLevel.dimension() == Level.OVERWORLD) {
            ChunkPos chunkPos = event.getChunk().getPos();
            if(serverLevel.random.nextInt(1500) == 0) {
                synchronized (QUEUE) {
                    QUEUE.add(chunkPos);
                }
            }
        }
    }

    @SubscribeEvent
    public void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel serverLevel && serverLevel.dimension() == Level.OVERWORLD) {
            for (int i = 0; i < 8; i++) {
                ChunkPos pos;
                synchronized (QUEUE) {
                    pos = QUEUE.poll();
                }
                if (pos == null) {
                    return;
                }
                try {
                    serverLevel.getChunk(pos.x, pos.z);
                    generateChunk(serverLevel, serverLevel.random.nextInt(pos.getMinBlockX(), pos.getMaxBlockX()), serverLevel.random.nextInt(pos.getMinBlockZ(), pos.getMaxBlockZ()));
                } catch (Exception e) {
                    probablyBetaCore.LOGGER.error("Failed to place in chunk {}", pos, e);
                }
            }
        }
    }

    public void generateChunk(ServerLevel serverLevel, int x, int z) {
        RandomSource randomSource = serverLevel.random;
        int radius = randomSource.nextInt(8, 72);
        FlyingMountain flyingMountain = new FlyingMountain(
                serverLevel,
                randomSource,
                x,
                z,
                radius,
                randomSource.nextInt(16, 48),
                randomSource.nextInt(1, 3) + 0.5F,
                4,
                2

        );
        flyingMountain.loadChunks();
        flyingMountain.originSquare();
        for(int i = 0; i < radius; i++) {
            flyingMountain.growAll();
        }
        flyingMountain.create();
    }
    private static final int[][] adjacentSquares = {
            {-1, -1}, {-1, 0}, {-1, 1}, {0, -1}, {0, 1}, {1, -1}, {1, 0}, {1, 1}
    };
    private static long key(int x, int z) {
        return BlockPos.asLong(x, 0, z);
    }
    private static class Square {
        public final int x;
        public int y;
        public final int z;
        public final double radius;
        public double weight = -1.0;
        public double growth = 0.0;
        public int adjacent = 0;
        public boolean isLog;
        private Square(WorldGenLevel level, int x, int z, int originX, int originZ) {
            this.x = x;
            this.z = z;
            this.y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            int deltaX = Math.abs(x - originX);
            int deltaZ = Math.abs(z - originZ);
            this.radius = Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);
            this.isLog = level.getBlockState(new BlockPos(x, this.y - 1, z)).is(BlockTags.LOGS);
        }
        private boolean grow() {
            double newWeight = this.weight + this.growth;
            boolean reachedZero = newWeight >= 0.0 && this.weight < 0.0;
            this.weight = newWeight;
            return reachedZero;
        }
    }
    private static class FlyingMountain {
        public final WorldGenLevel level;
        public final RandomSource randomSource;
        public final int originX;
        public final int originZ;
        private final int radius;
        private final int height;
        private final float depthScale;
        private final int maxVerticalGap;
        private final int depthOffset;
        public final Map<Long, Square> interior = new HashMap<>();
        public final Map<Long, Square> outside = new HashMap<>();
        public Square origin;
        private FlyingMountain(WorldGenLevel level, RandomSource randomSource, int originX, int originZ, int radius, int height, float depthScale, int maxVerticalGap, int depthOffset) {
            this.level = level;
            this.randomSource = randomSource;
            this.originX = originX;
            this.originZ = originZ;
            this.radius = radius;
            this.height = height;
            this.depthScale = depthScale;
            this.maxVerticalGap = maxVerticalGap;
            this.depthOffset = depthOffset;
        }
        private void originSquare() {
            long squareKey = key(originX, originZ);
            Square square = interior.get(squareKey);
            if(square == null) {
                square = outside.get(squareKey);
            }
            if(square == null) {
                square = new Square(level, originX, originZ, originX, originZ);
                outside.put(squareKey, square);
            }
            square.weight = -0.1;
            square.growth = 0.11;
            growSquare(square);
            this.origin = square;
        }
        private void addAdjacent(Square center) {
            int x = center.x;
            int y = center.y;
            int z = center.z;
            for(int[] offset : adjacentSquares) {
                int curX = x + offset[0];
                int curZ = z + offset[1];
                long squareKey = key(curX, curZ);
                Square square = interior.get(squareKey);
                if(square == null) {
                    square = outside.get(squareKey);
                }
                if(square == null) {
                    square = new Square(level, curX, curZ, originX, originZ);
                    outside.put(squareKey, square);
                }
                square.adjacent++;
                if(square.adjacent == 6) {
                    square.growth += 1;
                }
                if(square.isLog) {
                    square.y = y;
                }
                int heightDiff = Math.abs(y - square.y);
                double addedGrowth;
                if(heightDiff == 0) {
                    addedGrowth = 0.4714;
                } else if(heightDiff > maxVerticalGap) {
                    addedGrowth = 0;
                } else {
                    addedGrowth = (1 + maxVerticalGap - heightDiff) / (1 + maxVerticalGap * 4.5);
                }
                if(x != curX && z != curZ) {
                    addedGrowth /= 1.41421;
                }
                square.growth += addedGrowth;
            }
        }
        private void growSquare(WizardMountainChunkHook.Square square) {
            if(square.grow() && square.radius <= radius) {
                long squareKey = key(square.x, square.z);
                interior.put(squareKey, square);
                outside.remove(squareKey);
                addAdjacent(square);
            }
        }
        private void growAll() {
            for(Square square : new ArrayList<>(outside.values())) {
                growSquare(square);
            }
            for(Square square : new ArrayList<>(interior.values())) {
                square.grow();
            }
        }
        private void create() {
            if(interior.isEmpty()) {
                return;
            }
            for(Square square : interior.values()) {
                int y = square.y;
                int thisDepth = (int) (depthScale * (((6 / origin.weight) * square.weight * (radius - square.radius)/radius ) +0.1 + randomSource.nextDouble() * 3));
                thisDepth += 2 + depthOffset;
                int startY = y - thisDepth;
                if(startY < level.getMinBuildHeight()) {
                    startY = level.getMinBuildHeight();
                }
                int endY = level.getHeight(Heightmap.Types.WORLD_SURFACE, square.x, square.z);
                for(int j = endY; j > startY; j--) {
                    int newY = j + height;
                    BlockPos blockPos = new BlockPos(square.x, j, square.z);
                    if(newY >= level.getMaxBuildHeight()) {
                        continue;
                    }
                    BlockState blockState = level.getBlockState(blockPos);
                    BlockPos newBlockPos = new BlockPos(square.x, newY, square.z);
                    if(!blockState.is(BlockTags.FEATURES_CANNOT_REPLACE) && !level.getBlockState(newBlockPos).is(BlockTags.FEATURES_CANNOT_REPLACE)) {
                        if(j == startY + 1 || j == startY + 2) {
                            if (blockState.is(Blocks.SAND)) {
                                blockState = Blocks.SANDSTONE.defaultBlockState();
                            } else if (blockState.is(Blocks.GRAVEL)) {
                                blockState = Blocks.STONE.defaultBlockState();
                            }
                        }
                        level.setBlock(newBlockPos, blockState, 3);
                        level.setBlock(blockPos, Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            }
        }
        private void loadChunks() {
            for (int chunkX = (originX - radius) >> 4; chunkX <= (originX + radius) >> 4; chunkX++) {
                for (int chunkZ = (originZ - radius) >> 4; chunkZ <= (originZ + radius) >> 4; chunkZ++) {
                    level.getChunk(chunkX, chunkZ);
                }
            }
        }
    }
}
