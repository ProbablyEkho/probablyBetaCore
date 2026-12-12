package dev.probablyekho.pbcore.worldgen;

import dev.probablyekho.pbcore.probablyBetaCore;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.ArrayDeque;
import java.util.Deque;

public final class WorldAxisMarkChunkHook {
    private static final Deque<ChunkPos> QUEUE = new ArrayDeque<>();

    @SubscribeEvent
    public void onChunkLoad(ChunkEvent.Load event) {
        if (event.isNewChunk() && event.getLevel() instanceof ServerLevel serverLevel && serverLevel.dimension() == Level.OVERWORLD) {
            ChunkPos chunkPos = event.getChunk().getPos();
            if(chunkPos.x == 0 || chunkPos.z == 0) {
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
                    generateChunk(serverLevel, pos);
                } catch (Exception e) {
                    probablyBetaCore.LOGGER.error("Failed to place in chunk {}", pos, e);
                }
            }
        }
    }

    private void generateChunk(ServerLevel serverLevel, ChunkPos chunkPos) {
        int minX = chunkPos.getMinBlockX();
        int maxX = chunkPos.getMaxBlockX();
        int minZ = chunkPos.getMinBlockZ();
        int maxZ = chunkPos.getMaxBlockZ();
        if (minZ <= 0 && maxZ >= 0) {
            for (int x = minX; x <= maxX; x++) {
                if (x == 0) {
                    generatePole(serverLevel, x, 0);
                }
                else if (Math.floorMod(x, 10000) == 0) {
                    generatePyramid(serverLevel, x, 0);
                }
                else if (Math.floorMod(x, 100) == 0) {
                    generatePole(serverLevel, x, 0);
                }
            }
        }
        if (minX <= 0 && maxX >= 0) {
            for (int z = minZ; z <= maxZ; z++) {
                if(z != 0 && Math.floorMod(z, 10000) == 0) {
                    generatePyramid(serverLevel, 0, z);
                }
                else if (z != 0 && Math.floorMod(z, 100) == 0) {
                    generatePole(serverLevel, 0, z);
                }
            }
        }
    }

    private void generatePole(ServerLevel serverLevel, int x, int z) {
        boolean isAtCenter = x == 0 && z == 0;
        int topY = serverLevel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) + (isAtCenter ? 9 : 4);
        for (int y = serverLevel.getMinBuildHeight(); y <= topY; y++) {
            BlockPos pos = new BlockPos(x, y, z);
            if (!serverLevel.getBlockState(pos).is(BlockTags.FEATURES_CANNOT_REPLACE)) {
                serverLevel.setBlock(pos, Blocks.GRANITE.defaultBlockState(), 2);
            }
        }
        if (isAtCenter) {
            for(Direction direction : Direction.Plane.HORIZONTAL) {
                serverLevel.setBlock(new BlockPos(x, topY, z).relative(direction), Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, direction), 2);
            }
        }
    }

    private void generatePyramid(ServerLevel serverLevel, int x, int z) {
        for(int y = 128; y >= 32; y--) {
            for(int px = x - (96 - y); px <= x + (96 - y); px++) {
                for(int pz = z - (96 - y); pz <= z + (96 - y); pz++) {
                    if (px == x - (96 - y) || px == x + (96 - y) || pz == z - (96 - y) || pz == z + (96 - y)) {
                        BlockPos pos = new BlockPos(px, y, pz);
                        if (!serverLevel.getBlockState(pos).is(BlockTags.FEATURES_CANNOT_REPLACE)) {
                            if (serverLevel.random.nextInt(2) != 0) {
                                serverLevel.setBlock(pos, Blocks.POLISHED_GRANITE.defaultBlockState(), 2);
                            } else {
                                serverLevel.setBlock(pos, Blocks.GRANITE.defaultBlockState(), 2);
                            }
                        }
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent event) {
        synchronized (QUEUE) {
            QUEUE.clear();
        }
    }
}
