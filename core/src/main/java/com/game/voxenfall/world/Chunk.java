package com.game.voxenfall.world;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes.Usage;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.FloatArray;
import com.badlogic.gdx.utils.ShortArray;
import com.game.voxenfall.ui.TextureAtlas;

public class Chunk implements Disposable {
    public static final int SIZE = 16;
    public static final int HEIGHT = 128;

    public final int chunkX;
    public final int chunkZ;

    private final byte[][][] blocks = new byte[SIZE][HEIGHT][SIZE];
    private Mesh solidMesh;
    private Mesh liquidMesh;
    private boolean dirty = true;

    public Chunk(int chunkX, int chunkZ) {
        this.chunkX = chunkX;
        this.chunkZ = chunkZ;
    }

    public BlockType getLocalBlock(int lx, int y, int lz) {
        if (lx < 0 || lx >= SIZE || y < 0 || y >= HEIGHT || lz < 0 || lz >= SIZE) return BlockType.AIR;
        return BlockType.fromId(blocks[lx][y][lz]);
    }

    public void setLocalBlock(int lx, int y, int lz, BlockType type) {
        if (lx < 0 || lx >= SIZE || y < 0 || y >= HEIGHT || lz < 0 || lz >= SIZE) return;
        blocks[lx][y][lz] = type.id;
        dirty = true;
    }

    public void markDirty() { this.dirty = true; }

    public void renderSolid(ShaderProgram shader, World world, TextureAtlas atlas) {
        if (dirty) {
            rebuildMeshes(world, atlas);
            dirty = false;
        }
        if (solidMesh != null && solidMesh.getNumIndices() > 0) {
            solidMesh.render(shader, GL20.GL_TRIANGLES);
        }
    }

    public void renderLiquid(ShaderProgram shader) {
        if (liquidMesh != null && liquidMesh.getNumIndices() > 0) {
            liquidMesh.render(shader, GL20.GL_TRIANGLES);
        }
    }

    private boolean isOpaque(World world, int x, int y, int z) {
        BlockType b = world.getBlock(x, y, z);
        return b.solid && b != BlockType.OAK_LEAVES;
    }

    private void rebuildMeshes(World world, TextureAtlas atlas) {
        if (solidMesh != null) solidMesh.dispose();
        if (liquidMesh != null) liquidMesh.dispose();

        FloatArray solidVerts = new FloatArray();
        ShortArray solidIdx = new ShortArray();
        FloatArray liquidVerts = new FloatArray();
        ShortArray liquidIdx = new ShortArray();

        float topShade = Color.toFloatBits(1.0f, 1.0f, 1.0f, 1.0f);
        float bottomShade = Color.toFloatBits(0.55f, 0.55f, 0.55f, 1f);
        float nsShade = Color.toFloatBits(0.86f, 0.86f, 0.86f, 1f);
        float ewShade = Color.toFloatBits(0.74f, 0.74f, 0.74f, 1f);

        int startX = chunkX * SIZE;
        int startZ = chunkZ * SIZE;

        for (int lx = 0; lx < SIZE; lx++) {
            for (int y = 0; y < HEIGHT; y++) {
                for (int lz = 0; lz < SIZE; lz++) {
                    BlockType block = getLocalBlock(lx, y, lz);
                    if (block == BlockType.AIR) continue;

                    int wx = startX + lx;
                    int wz = startZ + lz;

                    if (block.crossPlant) {
                        addCrossPlant(solidVerts, solidIdx, atlas, wx, y, wz,
                            block.sideTile, block.alternateSideTile, topShade);
                        // Preserve the water surface around non-colliding underwater plants.
                        if (block == BlockType.SEAGRASS || block == BlockType.KELP_CLUSTER) {
                            if (shouldDrawLiquidFace(world, wx, y + 1, wz)) addFace(liquidVerts, liquidIdx, atlas, wx, y, wz, 0, BlockType.WATER.topTile, topShade, 1f);
                            if (shouldDrawLiquidFace(world, wx, y, wz + 1)) addFace(liquidVerts, liquidIdx, atlas, wx, y, wz, 2, BlockType.WATER.sideTile, nsShade, 1f);
                            if (shouldDrawLiquidFace(world, wx, y, wz - 1)) addFace(liquidVerts, liquidIdx, atlas, wx, y, wz, 3, BlockType.WATER.sideTile, nsShade, 1f);
                            if (shouldDrawLiquidFace(world, wx + 1, y, wz)) addFace(liquidVerts, liquidIdx, atlas, wx, y, wz, 4, BlockType.WATER.sideTile, ewShade, 1f);
                            if (shouldDrawLiquidFace(world, wx - 1, y, wz)) addFace(liquidVerts, liquidIdx, atlas, wx, y, wz, 5, BlockType.WATER.sideTile, ewShade, 1f);
                        }
                    } else if (block.solid) {
                        if (!isOpaque(world, wx, y + 1, wz)) addFace(solidVerts, solidIdx, atlas, wx, y, wz, 0, block.topTile, topShade, 1f);
                        if (!isOpaque(world, wx, y - 1, wz)) addFace(solidVerts, solidIdx, atlas, wx, y, wz, 1, block.bottomTile, bottomShade, 1f);
                        if (!isOpaque(world, wx, y, wz + 1)) addFace(solidVerts, solidIdx, atlas, wx, y, wz, 2, block.sideTile, nsShade, 1f);
                        if (!isOpaque(world, wx, y, wz - 1)) addFace(solidVerts, solidIdx, atlas, wx, y, wz, 3, block.sideTile, nsShade, 1f);
                        if (!isOpaque(world, wx + 1, y, wz)) addFace(solidVerts, solidIdx, atlas, wx, y, wz, 4, block.sideTile, ewShade, 1f);
                        if (!isOpaque(world, wx - 1, y, wz)) addFace(solidVerts, solidIdx, atlas, wx, y, wz, 5, block.sideTile, ewShade, 1f);
                    } else if (block.liquid) {
                        float topH = isWaterOrKelp(world, wx, y + 1, wz) ? 1.0f : 0.88f;
                        if (shouldDrawLiquidFace(world, wx, y + 1, wz)) addFace(liquidVerts, liquidIdx, atlas, wx, y, wz, 0, block.topTile, topShade, topH);
                        if (shouldDrawLiquidFace(world, wx, y - 1, wz)) addFace(liquidVerts, liquidIdx, atlas, wx, y, wz, 1, block.bottomTile, bottomShade, topH);
                        if (shouldDrawLiquidFace(world, wx, y, wz + 1)) addFace(liquidVerts, liquidIdx, atlas, wx, y, wz, 2, block.sideTile, nsShade, topH);
                        if (shouldDrawLiquidFace(world, wx, y, wz - 1)) addFace(liquidVerts, liquidIdx, atlas, wx, y, wz, 3, block.sideTile, nsShade, topH);
                        if (shouldDrawLiquidFace(world, wx + 1, y, wz)) addFace(liquidVerts, liquidIdx, atlas, wx, y, wz, 4, block.sideTile, ewShade, topH);
                        if (shouldDrawLiquidFace(world, wx - 1, y, wz)) addFace(liquidVerts, liquidIdx, atlas, wx, y, wz, 5, block.sideTile, ewShade, topH);
                    }
                }
            }
        }

        solidMesh = buildMesh(solidVerts, solidIdx);
        liquidMesh = buildMesh(liquidVerts, liquidIdx);
    }

    private boolean isWaterOrKelp(World world, int x, int y, int z) {
        BlockType b = world.getBlock(x, y, z);
        return b.liquid || b.crossPlant;
    }

    private boolean shouldDrawLiquidFace(World world, int nx, int ny, int nz) {
        BlockType neighbor = world.getBlock(nx, ny, nz);
        return (!neighbor.solid || neighbor == BlockType.OAK_LEAVES) && !neighbor.liquid && !neighbor.crossPlant;
    }

    private void addCrossPlant(FloatArray v, ShortArray idx, TextureAtlas atlas,
                               float x, float y, float z, int firstTile, int secondTile, float shade) {
        // The seagrass glTF has two crossed planes. The clustered-kelp glTF also
        // has two UV regions, so each diagonal receives its matching half-texture.
        addCrossPlane(v, idx, atlas, x, y, z,
            x + 0.12f, z + 0.12f,
            x + 0.88f, z + 0.88f,
            firstTile, shade);
        addCrossPlane(v, idx, atlas, x, y, z,
            x + 0.88f, z + 0.12f,
            x + 0.12f, z + 0.88f,
            secondTile, shade);
    }

    private void addCrossPlane(FloatArray v, ShortArray idx, TextureAtlas atlas,
                               float x, float y, float z,
                               float x0, float z0, float x1, float z1,
                               int tileIndex, float shade) {
        float pad = atlas.getUvInset();
        float u0 = atlas.getU(tileIndex) + pad;
        float v0 = atlas.getV(tileIndex) + pad;
        float u1 = atlas.getU(tileIndex) + atlas.getTileUVSize() - pad;
        float v1 = atlas.getV(tileIndex) + atlas.getTileUVSize() - pad;

        addQuad(v, idx, x0, y, z0, x1, y, z1, x1, y + 1f, z1, x0, y + 1f, z0,
            shade, u0, v0, u1, v1);
        addQuad(v, idx, x1, y, z1, x0, y, z0, x0, y + 1f, z0, x1, y + 1f, z1,
            shade, u0, v0, u1, v1);
    }

    private void addQuad(FloatArray v, ShortArray idx,
                         float x0, float y0, float z0, float x1, float y1, float z1,
                         float x2, float y2, float z2, float x3, float y3, float z3,
                         float shade, float u0, float v0, float u1, float v1) {
        short start = (short) (v.size / 6);
        addVert(v, x0, y0, z0, shade, u0, v1);
        addVert(v, x1, y1, z1, shade, u1, v1);
        addVert(v, x2, y2, z2, shade, u1, v0);
        addVert(v, x3, y3, z3, shade, u0, v0);
        idx.add(start, (short) (start + 1), (short) (start + 2));
        idx.add(start, (short) (start + 2), (short) (start + 3));
    }

    private Mesh buildMesh(FloatArray verts, ShortArray idx) {
        Mesh m = new Mesh(true, verts.size / 6, idx.size,
            new VertexAttribute(Usage.Position, 3, "a_position"),
            new VertexAttribute(Usage.ColorPacked, 4, "a_color"),
            new VertexAttribute(Usage.TextureCoordinates, 2, "a_texCoord0"));
        m.setVertices(verts.toArray());
        m.setIndices(idx.toArray());
        return m;
    }

    private void addFace(FloatArray v, ShortArray idx, TextureAtlas atlas, float x, float y, float z, int face, int tileIndex, float shade, float h) {
        short start = (short) (v.size / 6);
        float pad = atlas.getUvInset();
        float u0 = atlas.getU(tileIndex) + pad;
        float v0 = atlas.getV(tileIndex) + pad;
        float u1 = atlas.getU(tileIndex) + atlas.getTileUVSize() - pad;
        float v1 = atlas.getV(tileIndex) + atlas.getTileUVSize() - pad;

        switch (face) {
            case 0:
                addVert(v, x, y + h, z + 1, shade, u0, v1); addVert(v, x + 1, y + h, z + 1, shade, u1, v1);
                addVert(v, x + 1, y + h, z, shade, u1, v0); addVert(v, x, y + h, z, shade, u0, v0); break;
            case 1:
                addVert(v, x, y, z, shade, u0, v1); addVert(v, x + 1, y, z, shade, u1, v1);
                addVert(v, x + 1, y, z + 1, shade, u1, v0); addVert(v, x, y, z + 1, shade, u0, v0); break;
            case 2:
                addVert(v, x, y, z + 1, shade, u0, v1); addVert(v, x + 1, y, z + 1, shade, u1, v1);
                addVert(v, x + 1, y + h, z + 1, shade, u1, v0); addVert(v, x, y + h, z + 1, shade, u0, v0); break;
            case 3:
                addVert(v, x + 1, y, z, shade, u0, v1); addVert(v, x, y, z, shade, u1, v1);
                addVert(v, x, y + h, z, shade, u1, v0); addVert(v, x + 1, y + h, z, shade, u0, v0); break;
            case 4:
                addVert(v, x + 1, y, z + 1, shade, u0, v1); addVert(v, x + 1, y, z, shade, u1, v1);
                addVert(v, x + 1, y + h, z, shade, u1, v0); addVert(v, x + 1, y + h, z + 1, shade, u0, v0); break;
            case 5:
                addVert(v, x, y, z, shade, u0, v1); addVert(v, x, y, z + 1, shade, u1, v1);
                addVert(v, x, y + h, z + 1, shade, u1, v0); addVert(v, x, y + h, z, shade, u0, v0); break;
        }
        idx.add(start, (short) (start + 1), (short) (start + 2));
        idx.add(start, (short) (start + 2), (short) (start + 3));
    }
    private void addVert(FloatArray v, float x, float y, float z, float colorBits, float u, float vCoord) {
        v.add(x); v.add(y); v.add(z); v.add(colorBits); v.add(u); v.add(vCoord);
    }
    @Override
    public void dispose() {
        if (solidMesh != null) solidMesh.dispose();
        if (liquidMesh != null) liquidMesh.dispose();
    }
}
