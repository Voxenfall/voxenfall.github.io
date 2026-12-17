package com.game.voxenfall.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Disposable;
import com.game.voxenfall.player.Player;
import com.game.voxenfall.world.BlockType;

public class Hud implements Disposable {
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final Matrix4 projection = new Matrix4();

    public static final BlockType[] HOTBAR_BLOCKS = {
        BlockType.GRASS,
        BlockType.DIRT,
        BlockType.COBBLESTONE,
        BlockType.OAK_LOG,
        BlockType.OAK_LEAVES,
        BlockType.WOOL
    };

    public void render(Player player, int width, int height) {
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        projection.setToOrtho2D(0, 0, width, height);
        shapes.setProjectionMatrix(projection);

        float scale = Math.max(1.0f, height / 720f);

        drawCrosshair(width, height, scale);
        drawHotbarAndHearts(player, width, scale);

        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void drawCrosshair(int width, int height, float scale) {
        float cx = width / 2f;
        float cy = height / 2f;
        float len = 9f * scale;
        float thick = Math.max(2f, 1.5f * scale);

        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.95f, 0.95f, 0.95f, 0.9f);
        shapes.rect(cx - len, cy - thick / 2f, len * 2f, thick);
        shapes.rect(cx - thick / 2f, cy - len, thick, len * 2f);
        shapes.end();
    }

    private void drawHotbarAndHearts(Player player, int width, float scale) {
        int slots = HOTBAR_BLOCKS.length;
        float slotSize = 54f * scale;
        float border = 4f * scale;
        float barWidth = slots * (slotSize + border) + border;
        float barHeight = slotSize + border * 2f;
        float startX = (width - barWidth) / 2f;
        float startY = 18f * scale;

        shapes.begin(ShapeRenderer.ShapeType.Filled);

        // 1. Outer dark frame + inner beveled Minecraft-style hotbar
        shapes.setColor(0.08f, 0.08f, 0.10f, 0.92f);
        shapes.rect(startX - 2 * scale, startY - 2 * scale, barWidth + 4 * scale, barHeight + 4 * scale);
        shapes.setColor(0.22f, 0.22f, 0.25f, 0.92f);
        shapes.rect(startX, startY, barWidth, barHeight);

        for (int i = 0; i < slots; i++) {
            float sx = startX + border + i * (slotSize + border);
            float sy = startY + border;

            // Recessed slot background
            shapes.setColor(0.14f, 0.14f, 0.16f, 0.95f);
            shapes.rect(sx, sy, slotSize, slotSize);

            // Top/left inner shadow for depth
            shapes.setColor(0.07f, 0.07f, 0.09f, 0.9f);
            shapes.rect(sx, sy + slotSize - 3 * scale, slotSize, 3 * scale);
            shapes.rect(sx, sy, 3 * scale, slotSize);

            // 3D Isometric Block Icon inside slot!
            drawIsometricBlock(HOTBAR_BLOCKS[i], sx + slotSize / 2f, sy + slotSize / 2f, slotSize * 0.34f);
        }

        // 2. 10 Larger Pixel Hearts aligned above the hotbar
        float heartPx = 2.6f * scale;
        float heartSpacing = 24f * scale;
        float heartStartX = startX;
        float heartY = startY + barHeight + 10f * scale;

        for (int h = 0; h < 10; h++) {
            boolean full = (player.health >= (h + 1) * 2);
            drawPixelHeart(heartStartX + h * heartSpacing, heartY, heartPx, full);
        }

        shapes.end();

        // 3. Thick crisp white selection frame around active slot
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        float selX = startX + border + player.selectedSlot * (slotSize + border);
        float selY = startY + border;
        float t = 3.5f * scale;

        shapes.setColor(0.96f, 0.96f, 0.98f, 1f);
        shapes.rect(selX - t, selY + slotSize, slotSize + t * 2, t); // Top
        shapes.rect(selX - t, selY - t, slotSize + t * 2, t);        // Bottom
        shapes.rect(selX - t, selY, t, slotSize);                    // Left
        shapes.rect(selX + slotSize, selY, t, slotSize);             // Right
        shapes.end();
    }

    private void drawIsometricBlock(BlockType type, float cx, float cy, float r) {
        Color top, left, right;
        switch (type) {
            case GRASS:
                top = new Color(0.38f, 0.78f, 0.24f, 1f);
                left = new Color(0.54f, 0.38f, 0.24f, 1f);
                right = new Color(0.42f, 0.29f, 0.18f, 1f);
                break;
            case DIRT:
                top = new Color(0.58f, 0.41f, 0.26f, 1f);
                left = new Color(0.50f, 0.35f, 0.22f, 1f);
                right = new Color(0.40f, 0.28f, 0.17f, 1f);
                break;
            case COBBLESTONE:
                top = new Color(0.68f, 0.69f, 0.71f, 1f);
                left = new Color(0.55f, 0.56f, 0.58f, 1f);
                right = new Color(0.43f, 0.44f, 0.46f, 1f);
                break;
            case OAK_LOG:
                top = new Color(0.72f, 0.56f, 0.34f, 1f);
                left = new Color(0.42f, 0.29f, 0.16f, 1f);
                right = new Color(0.32f, 0.22f, 0.12f, 1f);
                break;
            case OAK_LEAVES:
                top = new Color(0.28f, 0.70f, 0.19f, 1f);
                left = new Color(0.20f, 0.54f, 0.14f, 1f);
                right = new Color(0.14f, 0.42f, 0.10f, 1f);
                break;
            case WOOL:
            default:
                top = new Color(0.98f, 0.98f, 0.96f, 1f);
                left = new Color(0.86f, 0.86f, 0.84f, 1f);
                right = new Color(0.74f, 0.74f, 0.72f, 1f);
                break;
        }

        float dx = r * 0.866f;
        float dy = r * 0.5f;

        // Top diamond
        shapes.setColor(top);
        shapes.triangle(cx, cy + r, cx - dx, cy + dy, cx, cy);
        shapes.triangle(cx, cy + r, cx, cy, cx + dx, cy + dy);

        // Left face
        shapes.setColor(left);
        shapes.triangle(cx - dx, cy + dy, cx - dx, cy - dy, cx, cy - r);
        shapes.triangle(cx - dx, cy + dy, cx, cy - r, cx, cy);

        // Right face
        shapes.setColor(right);
        shapes.triangle(cx, cy, cx, cy - r, cx + dx, cy - dy);
        shapes.triangle(cx, cy, cx + dx, cy - dy, cx + dx, cy + dy);

        // Green grass rim on left/right faces of Grass block
        if (type == BlockType.GRASS) {
            shapes.setColor(0.30f, 0.66f, 0.19f, 1f);
            shapes.triangle(cx - dx, cy + dy, cx - dx, cy + dy * 0.35f, cx, cy - r * 0.32f);
            shapes.triangle(cx - dx, cy + dy, cx, cy - r * 0.32f, cx, cy);
            shapes.setColor(0.24f, 0.55f, 0.15f, 1f);
            shapes.triangle(cx, cy, cx, cy - r * 0.32f, cx + dx, cy + dy * 0.35f);
            shapes.triangle(cx, cy, cx + dx, cy + dy * 0.35f, cx + dx, cy + dy);
        }
    }

    private void drawPixelHeart(float x, float y, float px, boolean full) {
        int[][] heart = {
            {0,0,1,1,0,1,1,0,0},
            {0,1,2,2,1,2,2,1,0},
            {1,2,3,2,2,2,2,2,1},
            {1,2,2,2,2,2,2,2,1},
            {0,1,2,2,2,2,2,1,0},
            {0,0,1,2,2,2,1,0,0},
            {0,0,0,1,2,1,0,0,0},
            {0,0,0,0,1,0,0,0,0}
        };

        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 9; col++) {
                int cell = heart[7 - row][col];
                if (cell == 0) continue;
                if (cell == 1) shapes.setColor(0.08f, 0.04f, 0.04f, 1f);
                else if (!full) shapes.setColor(0.22f, 0.22f, 0.24f, 0.85f);
                else if (cell == 3) shapes.setColor(1.0f, 0.78f, 0.78f, 1f);
                else shapes.setColor(0.92f, 0.11f, 0.14f, 1f);

                shapes.rect(x + col * px, y + row * px, px, px);
            }
        }
    }

    @Override
    public void dispose() { shapes.dispose(); }
}

