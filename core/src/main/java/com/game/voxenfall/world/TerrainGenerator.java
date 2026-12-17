package com.game.voxenfall.world;

import java.util.Random;

public class TerrainGenerator {
    public static final int SEA_LEVEL = 42;
    private final long seed;

    public TerrainGenerator(long seed) {
        this.seed = seed;
    }

    public void generateChunk(Chunk chunk, World world) {
        int startX = chunk.chunkX * Chunk.SIZE;
        int startZ = chunk.chunkZ * Chunk.SIZE;
        Random rng = new Random(seed ^ (chunk.chunkX * 341873128712L + chunk.chunkZ * 132897987541L));

        for (int lx = 0; lx < Chunk.SIZE; lx++) {
            for (int lz = 0; lz < Chunk.SIZE; lz++) {
                int wx = startX + lx;
                int wz = startZ + lz;
                int height = getTerrainHeight(wx, wz);
                boolean isGravelPatch = (Math.sin(wx * 0.14 + wz * 0.11) +
                    Math.cos(wx * 0.08 - wz * 0.13)) > 1.15;

                for (int y = 0; y <= Math.max(height, SEA_LEVEL); y++) {
                    if (y < height - 3) {
                        chunk.setLocalBlock(lx, y, lz, BlockType.STONE);
                    } else if (y < height) {
                        if (height <= SEA_LEVEL + 1) {
                            chunk.setLocalBlock(lx, y, lz, isGravelPatch ? BlockType.GRAVEL : BlockType.SAND);
                        } else {
                            chunk.setLocalBlock(lx, y, lz, BlockType.DIRT);
                        }
                    } else if (y == height) {
                        if (height <= SEA_LEVEL + 1) {
                            chunk.setLocalBlock(lx, y, lz, isGravelPatch ? BlockType.GRAVEL : BlockType.SAND);
                        } else {
                            chunk.setLocalBlock(lx, y, lz, BlockType.GRASS);
                        }
                    } else if (y <= SEA_LEVEL) {
                        chunk.setLocalBlock(lx, y, lz, BlockType.WATER);
                    }
                }

                // Underwater plants use only the two real plant assets in assets/.
                int waterDepth = SEA_LEVEL - height;
                if (waterDepth >= 2) {
                    int plantRoll = rng.nextInt(14);
                    if (plantRoll == 0) {
                        chunk.setLocalBlock(lx, height + 1, lz, BlockType.KELP_CLUSTER);
                    } else if (plantRoll <= 4) {
                        int plantHeight = Math.min(waterDepth - 1, 1 + rng.nextInt(3));
                        for (int k = 1; k <= plantHeight; k++) {
                            chunk.setLocalBlock(lx, height + k, lz, BlockType.SEAGRASS);
                        }
                    } else if (plantRoll == 5 && rng.nextInt(4) == 0) {
                        chunk.setLocalBlock(lx, height + 1, lz, BlockType.COBBLESTONE);
                    }
                }
            }
        }

        int treeAttempts = rng.nextInt(3);
        for (int i = 0; i < treeAttempts; i++) {
            int lx = 2 + rng.nextInt(Chunk.SIZE - 4);
            int lz = 2 + rng.nextInt(Chunk.SIZE - 4);
            int groundY = getTerrainHeight(startX + lx, startZ + lz);

            if (groundY > SEA_LEVEL + 2 && groundY < Chunk.HEIGHT - 10) {
                placeTree(chunk, lx, groundY + 1, lz, rng);
            }
        }
    }

    private void placeTree(Chunk chunk, int lx, int baseY, int lz, Random rng) {
        int trunkHeight = 4 + rng.nextInt(2);
        for (int dy = trunkHeight - 2; dy <= trunkHeight + 1; dy++) {
            int radius = dy >= trunkHeight ? 1 : 2;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.abs(dx) == radius && Math.abs(dz) == radius && dy == trunkHeight + 1) continue;
                    if (chunk.getLocalBlock(lx + dx, baseY + dy, lz + dz) == BlockType.AIR) {
                        chunk.setLocalBlock(lx + dx, baseY + dy, lz + dz, BlockType.OAK_LEAVES);
                    }
                }
            }
        }
        for (int dy = 0; dy < trunkHeight; dy++) {
            chunk.setLocalBlock(lx, baseY + dy, lz, BlockType.OAK_LOG);
        }
    }

    public int getTerrainHeight(int x, int z) {
        double n1 = Math.sin(x * 0.045 + seed * 0.01) * Math.cos(z * 0.045 - seed * 0.01) * 7.0;
        double n2 = Math.sin((x + z) * 0.09) * 3.0;
        double n3 = Math.cos(x * 0.18 - z * 0.15) * 1.5;
        return (int) Math.round(SEA_LEVEL + 3 + n1 + n2 + n3);
    }
}
