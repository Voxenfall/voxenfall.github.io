package com.game.voxenfall.world;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.IntArray;
import com.game.voxenfall.ui.TextureAtlas;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public class World implements Disposable {
    public static final int RENDER_DISTANCE = 4;

    private final Map<Long, Chunk> chunks = new HashMap<>();
    private final TerrainGenerator generator;
    private final TextureAtlas atlas;

    private float physicsTickTimer = 0f;
    private int tickCounter = 0;
    private final IntArray activeUpdates = new IntArray();

    public World(TextureAtlas atlas, long seed) {
        this.atlas = atlas;
        this.generator = new TerrainGenerator(seed);
    }

    private long chunkKey(int cx, int cz) {
        return (((long) cx) << 32) | (cz & 0xFFFFFFFFL);
    }

    public void updateAroundPlayer(Vector3 playerPos) {
        float dt = Gdx.graphics.getDeltaTime();

        int playerChunkX = ((int) Math.floor(playerPos.x)) >> 4;
        int playerChunkZ = ((int) Math.floor(playerPos.z)) >> 4;

        for (int cx = playerChunkX - RENDER_DISTANCE; cx <= playerChunkX + RENDER_DISTANCE; cx++) {
            for (int cz = playerChunkZ - RENDER_DISTANCE; cz <= playerChunkZ + RENDER_DISTANCE; cz++) {
                long key = chunkKey(cx, cz);
                if (!chunks.containsKey(key)) {
                    Chunk chunk = new Chunk(cx, cz);
                    generator.generateChunk(chunk, this);
                    chunks.put(key, chunk);
                    markNeighborsDirty(cx, cz);
                }
            }
        }

        Iterator<Map.Entry<Long, Chunk>> it = chunks.entrySet().iterator();
        while (it.hasNext()) {
            Chunk c = it.next().getValue();
            if (Math.abs(c.chunkX - playerChunkX) > RENDER_DISTANCE + 2 ||
                Math.abs(c.chunkZ - playerChunkZ) > RENDER_DISTANCE + 2) {
                c.dispose();
                it.remove();
            }
        }

        // Smooth 20-TPS physics cadence for falling blocks and liquids
        physicsTickTimer += dt;
        if (physicsTickTimer >= 0.05f) {
            physicsTickTimer = 0f;
            tickCounter++;
            processPhysicsUpdates();
        }
    }

    private void scheduleUpdateAround(int x, int y, int z) {
        int[][] dirs = {{0,0,0}, {0,1,0}, {0,-1,0}, {1,0,0}, {-1,0,0}, {0,0,1}, {0,0,-1}};
        for (int[] d : dirs) {
            int nx = x + d[0], ny = y + d[1], nz = z + d[2];
            if (ny >= 0 && ny < Chunk.HEIGHT) {
                activeUpdates.add(nx);
                activeUpdates.add(ny);
                activeUpdates.add(nz);
            }
        }
    }

    private void processPhysicsUpdates() {
        if (activeUpdates.size == 0) return;

        IntArray current = new IntArray(activeUpdates);
        activeUpdates.clear();

        for (int i = 0; i < current.size; i += 3) {
            int x = current.get(i);
            int y = current.get(i + 1);
            int z = current.get(i + 2);
            BlockType type = getBlock(x, y, z);

            // 1. Smooth fast gravity for Sand & Gravel
            if (type.gravityAffected && y > 0) {
                BlockType below = getBlock(x, y - 1, z);
                if (below == BlockType.AIR || below.liquid) {
                    setBlockInternal(x, y, z, below == BlockType.AIR ? BlockType.AIR : below);
                    setBlockInternal(x, y - 1, z, type);
                    scheduleUpdateAround(x, y, z);
                    scheduleUpdateAround(x, y - 1, z);
                }
            }
            // 2. Smooth gradual liquid flow (Water every 4 ticks, Lava every 10 ticks)
            else if ((type == BlockType.WATER && tickCounter % 4 == 0) ||
                (type == BlockType.LAVA && tickCounter % 10 == 0)) {
                if (y > 0) {
                    BlockType below = getBlock(x, y - 1, z);
                    if (below == BlockType.AIR) {
                        setBlockInternal(x, y - 1, z, type);
                        scheduleUpdateAround(x, y - 1, z);
                    } else if (below.solid) {
                        int[][] horiz = {{1,0}, {-1,0}, {0,1}, {0,-1}};
                        for (int[] h : horiz) {
                            int nx = x + h[0], nz = z + h[1];
                            if (getBlock(nx, y, nz) == BlockType.AIR && getBlock(nx, y - 1, nz).solid) {
                                if (countSameLiquidNeighbors(nx, y, nz, type) >= 1 && MathUtils.randomBoolean(0.35f)) {
                                    setBlockInternal(nx, y, nz, type);
                                    scheduleUpdateAround(nx, y, nz);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private int countSameLiquidNeighbors(int x, int y, int z, BlockType liquid) {
        int c = 0;
        if (getBlock(x + 1, y, z) == liquid) c++;
        if (getBlock(x - 1, y, z) == liquid) c++;
        if (getBlock(x, y, z + 1) == liquid) c++;
        if (getBlock(x, y, z - 1) == liquid) c++;
        return c;
    }

    private void markNeighborsDirty(int cx, int cz) {
        Chunk n1 = chunks.get(chunkKey(cx - 1, cz)); if (n1 != null) n1.markDirty();
        Chunk n2 = chunks.get(chunkKey(cx + 1, cz)); if (n2 != null) n2.markDirty();
        Chunk n3 = chunks.get(chunkKey(cx, cz - 1)); if (n3 != null) n3.markDirty();
        Chunk n4 = chunks.get(chunkKey(cx, cz + 1)); if (n4 != null) n4.markDirty();
    }

    public BlockType getBlock(int x, int y, int z) {
        if (y < 0 || y >= Chunk.HEIGHT) return BlockType.AIR;
        int cx = x >> 4;
        int cz = z >> 4;
        Chunk chunk = chunks.get(chunkKey(cx, cz));
        if (chunk == null) return BlockType.AIR;

        int lx = x & 15;
        int lz = z & 15;
        return chunk.getLocalBlock(lx, y, lz);
    }

    public void setBlock(int x, int y, int z, BlockType type) {
        setBlockInternal(x, y, z, type);
        scheduleUpdateAround(x, y, z);
    }

    private void setBlockInternal(int x, int y, int z, BlockType type) {
        if (y < 0 || y >= Chunk.HEIGHT) return;
        int cx = x >> 4;
        int cz = z >> 4;
        Chunk chunk = chunks.get(chunkKey(cx, cz));
        if (chunk == null) return;

        int lx = x & 15;
        int lz = z & 15;
        chunk.setLocalBlock(lx, y, lz, type);

        if (lx == 0) { Chunk c = chunks.get(chunkKey(cx - 1, cz)); if (c != null) c.markDirty(); }
        if (lx == Chunk.SIZE - 1) { Chunk c = chunks.get(chunkKey(cx + 1, cz)); if (c != null) c.markDirty(); }
        if (lz == 0) { Chunk c = chunks.get(chunkKey(cx, cz - 1)); if (c != null) c.markDirty(); }
        if (lz == Chunk.SIZE - 1) { Chunk c = chunks.get(chunkKey(cx, cz + 1)); if (c != null) c.markDirty(); }
    }

    public boolean isSolid(int x, int y, int z) { return getBlock(x, y, z).solid; }
    public boolean isLiquid(int x, int y, int z) { return getBlock(x, y, z).liquid; }

    public int getSpawnY(int x, int z) {
        return Math.max(generator.getTerrainHeight(x, z), TerrainGenerator.SEA_LEVEL) + 1;
    }

    public void render(ShaderProgram shader) {
        atlas.texture.bind(0);
        shader.setUniformi("u_texture", 0);
        shader.setUniformf("u_uvOffset", 0f, 0f);

        Gdx.gl.glDisable(GL20.GL_BLEND);
        for (Chunk chunk : chunks.values()) {
            chunk.renderSolid(shader, this, atlas);
        }

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        for (Chunk chunk : chunks.values()) {
            chunk.renderLiquid(shader);
        }
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    @Override
    public void dispose() {
        for (Chunk chunk : chunks.values()) {
            chunk.dispose();
        }
        chunks.clear();
    }
}
