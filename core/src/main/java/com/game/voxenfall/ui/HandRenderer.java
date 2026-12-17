package com.game.voxenfall.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes.Usage;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.FloatAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.TextureAttribute;
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Disposable;
import com.game.voxenfall.world.BlockType;

public class HandRenderer implements Disposable {
    private final PerspectiveCamera handCamera;
    private final ModelBatch batch;
    private final Environment environment;

    private final Model armModel;
    private final ModelInstance armInstance;
    private final Model blockModel;
    private final ModelInstance blockInstance;
    private final TextureAttribute blockTextureAttribute;

    private final Mesh blockMesh;
    private final float[] baseBlockVertices;
    private final float[] workingBlockVertices;
    private final int vertexSize;
    private final int normalOffset;
    private final int uvOffset;

    private BlockType texturedBlock;
    private float swingTimer = 0f;
    private float bobTimer = 0f;

    public HandRenderer(TextureAtlas atlas) {
        handCamera = new PerspectiveCamera(65f, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        handCamera.position.set(0f, 0f, 0f);
        handCamera.direction.set(0f, 0f, -1f);
        handCamera.up.set(0f, 1f, 0f);
        handCamera.near = 0.05f;
        handCamera.far = 10f;
        handCamera.update();

        batch = new ModelBatch();
        environment = new Environment();
        environment.set(new ColorAttribute(ColorAttribute.AmbientLight, 0.78f, 0.78f, 0.78f, 1f));
        environment.add(new DirectionalLight().set(0.42f, 0.42f, 0.42f, -0.4f, -0.8f, -0.5f));

        ModelBuilder modelBuilder = new ModelBuilder();

        Material skinMaterial = new Material(
            ColorAttribute.createDiffuse(new Color(0.76f, 0.54f, 0.40f, 1f))
        );
        armModel = modelBuilder.createBox(
            0.25f, 0.25f, 0.78f,
            skinMaterial,
            Usage.Position | Usage.Normal
        );
        armInstance = new ModelInstance(armModel);

        blockTextureAttribute = TextureAttribute.createDiffuse(atlas.texture);
        Material blockMaterial = new Material(
            blockTextureAttribute,
            FloatAttribute.createAlphaTest(0.5f)
        );
        blockModel = modelBuilder.createBox(
            0.36f, 0.36f, 0.36f,
            blockMaterial,
            Usage.Position | Usage.Normal | Usage.TextureCoordinates
        );
        blockInstance = new ModelInstance(blockModel);

        blockMesh = blockModel.meshes.first();
        VertexAttribute normalAttribute = blockMesh.getVertexAttribute(Usage.Normal);
        VertexAttribute textureAttribute = blockMesh.getVertexAttribute(Usage.TextureCoordinates);
        if (normalAttribute == null || textureAttribute == null) {
            throw new IllegalStateException("La mesh del blocco in mano deve avere Normal e TexCoord0.");
        }

        vertexSize = blockMesh.getVertexSize() / 4;
        normalOffset = normalAttribute.offset / 4;
        uvOffset = textureAttribute.offset / 4;
        baseBlockVertices = new float[blockMesh.getNumVertices() * vertexSize];
        workingBlockVertices = new float[baseBlockVertices.length];
        blockMesh.getVertices(baseBlockVertices);
        System.arraycopy(baseBlockVertices, 0, workingBlockVertices, 0, baseBlockVertices.length);
    }

    public void triggerSwing() {
        swingTimer = 1f;
    }

    public void update(float delta, boolean isWalking) {
        if (swingTimer > 0f) {
            swingTimer = Math.max(0f, swingTimer - delta * 4.5f);
        }

        if (isWalking) {
            bobTimer += delta * 9f;
        } else {
            bobTimer = 0f;
        }
    }

    public void render(BlockType heldBlock, int heldCount, TextureAtlas atlas) {
        boolean hasBlock = heldBlock != null && heldBlock != BlockType.AIR && heldCount > 0;
        if (hasBlock) applyBlockTexture(heldBlock, atlas);

        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glDepthMask(true);
        Gdx.gl.glDisable(GL20.GL_BLEND);
        Gdx.gl.glClear(GL20.GL_DEPTH_BUFFER_BIT);

        float bobX = MathUtils.cos(bobTimer) * 0.028f;
        float bobY = Math.abs(MathUtils.sin(bobTimer)) * 0.028f;
        float swing = MathUtils.sin(swingTimer * MathUtils.PI);
        float swingAngle = swing * 42f;
        float swingDrop = swing * 0.12f;

        batch.begin(handCamera);
        if (hasBlock) {
            blockInstance.transform.idt()
                .translate(0.43f + bobX, -0.40f - bobY - swingDrop, -0.92f)
                .rotate(0f, 1f, 0f, -32f - swingAngle * 0.35f)
                .rotate(1f, 0f, 0f, 16f - swingAngle);
            batch.render(blockInstance, environment);
        } else {
            armInstance.transform.idt()
                .translate(0.51f + bobX, -0.42f - bobY - swingDrop, -0.82f)
                .rotate(0f, 1f, 0f, -20f - swingAngle * 0.25f)
                .rotate(1f, 0f, 0f, 20f - swingAngle);
            batch.render(armInstance, environment);
        }
        batch.end();

        Gdx.gl.glDepthMask(true);
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void applyBlockTexture(BlockType block, TextureAtlas atlas) {
        if (block == texturedBlock) return;

        float inset = atlas.getUvInset();
        float span = atlas.getTileUVSize() - 2f * inset;
        int vertexCount = blockMesh.getNumVertices();

        for (int i = 0; i < vertexCount; i++) {
            int base = i * vertexSize;
            float normalY = baseBlockVertices[base + normalOffset + 1];
            int tile;
            if (normalY > 0.5f) {
                tile = block.topTile;
            } else if (normalY < -0.5f) {
                tile = block.bottomTile;
            } else {
                tile = block.sideTile;
            }

            float originalU = baseBlockVertices[base + uvOffset];
            float originalV = baseBlockVertices[base + uvOffset + 1];
            // ModelBuilder's side-face V axis is opposite to the atlas tile's vertical axis.
            // Flip only lateral faces; top and bottom faces keep their original UV orientation.
            boolean lateralFace = Math.abs(normalY) <= 0.5f;
            float correctedV = lateralFace ? 1f - originalV : originalV;
            workingBlockVertices[base + uvOffset] = atlas.getU(tile) + inset + originalU * span;
            workingBlockVertices[base + uvOffset + 1] = atlas.getV(tile) + inset + correctedV * span;
        }

        blockMesh.setVertices(workingBlockVertices);
        blockTextureAttribute.offsetU = 0f;
        blockTextureAttribute.offsetV = 0f;
        blockTextureAttribute.scaleU = 1f;
        blockTextureAttribute.scaleV = 1f;
        texturedBlock = block;
    }

    public void resize(int width, int height) {
        handCamera.viewportWidth = Math.max(1, width);
        handCamera.viewportHeight = Math.max(1, height);
        handCamera.update();
    }

    @Override
    public void dispose() {
        batch.dispose();
        armModel.dispose();
        blockModel.dispose();
    }
}
