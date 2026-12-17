package com.game.voxenfall.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.game.voxenfall.player.Player;
import com.game.voxenfall.world.BlockType;

public class HudRenderer implements Disposable {
    private final SpriteBatch batch;
    private final ShapeRenderer crosshairRenderer;
    private final ScreenViewport viewport;
    private final Texture hudTexture;
    private final Texture blockAtlasTexture;

    private final TextureRegion hotbarRegion;
    private final TextureRegion selectorRegion;
    private final TextureRegion xpEmptyRegion;
    private final TextureRegion xpFullBaseRegion;
    private final TextureRegion heartFull, heartHalf, heartEmpty;
    private final TextureRegion hungerFull, hungerHalf, hungerEmpty;
    private final TextureRegion armorFull, armorHalf, armorEmpty;
    private final TextureRegion[] digits = new TextureRegion[10];
    private final Texture whiteDigitsTexture;
    private final TextureRegion[] whiteDigits = new TextureRegion[10];

    public HudRenderer(TextureAtlas blockAtlas) {
        this.blockAtlasTexture = blockAtlas.texture;
        this.batch = new SpriteBatch();
        this.crosshairRenderer = new ShapeRenderer();
        this.viewport = new ScreenViewport();

        // Load hud_atlas.png safely into a Pixmap first to avoid native memory crash
        Pixmap rawHudPix = new Pixmap(Gdx.files.internal("hud_atlas.png"));
        this.hudTexture = new Texture(rawHudPix);
        this.hudTexture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);

        hotbarRegion = new TextureRegion(hudTexture, 0, 0, 182, 22);
        selectorRegion = new TextureRegion(hudTexture, 0, 24, 24, 24);

        xpEmptyRegion = new TextureRegion(hudTexture, 0, 50, 182, 5);
        xpFullBaseRegion = new TextureRegion(hudTexture, 0, 56, 182, 5);

        heartFull = new TextureRegion(hudTexture, 0, 64, 9, 9);
        heartHalf = new TextureRegion(hudTexture, 9, 64, 9, 9);
        heartEmpty = new TextureRegion(hudTexture, 18, 64, 9, 9);

        hungerFull = new TextureRegion(hudTexture, 32, 64, 9, 9);
        hungerHalf = new TextureRegion(hudTexture, 41, 64, 9, 9);
        hungerEmpty = new TextureRegion(hudTexture, 50, 64, 9, 9);

        armorFull = new TextureRegion(hudTexture, 64, 64, 9, 9);
        armorHalf = new TextureRegion(hudTexture, 73, 64, 9, 9);
        armorEmpty = new TextureRegion(hudTexture, 82, 64, 9, 9);

        for (int i = 0; i < 10; i++) {
            digits[i] = new TextureRegion(hudTexture, i * 7, 76, 7, 9);
        }

        // Safely generate pure white digits for Hotbar stack counts
        Pixmap whitePix = new Pixmap(70, 9, Pixmap.Format.RGBA8888);
        for (int x = 0; x < 70; x++) {
            for (int y = 0; y < 9; y++) {
                int pixel = rawHudPix.getPixel(x, 76 + y);
                int alpha = pixel & 0xFF;
                if (alpha > 0) {
                    int r = (pixel >>> 24) & 0xFF;
                    int g = (pixel >>> 16) & 0xFF;
                    if (g > r + 20) {
                        whitePix.setColor(1f, 1f, 1f, alpha / 255f);
                    } else {
                        whitePix.setColor(0.1f, 0.1f, 0.1f, alpha / 255f);
                    }
                    whitePix.drawPixel(x, y);
                }
            }
        }
        whiteDigitsTexture = new Texture(whitePix);
        whiteDigitsTexture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        for (int i = 0; i < 10; i++) {
            whiteDigits[i] = new TextureRegion(whiteDigitsTexture, i * 7, 0, 7, 9);
        }

        whitePix.dispose();
        rawHudPix.dispose();
    }

    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    public void render(Player player) {
        viewport.apply();
        int width = Gdx.graphics.getBackBufferWidth();
        int height = Gdx.graphics.getBackBufferHeight();

        int scale = Math.max(2, Math.round(height / 320f));

        float hotbarW = 182f * scale;
        float hotbarH = 22f * scale;
        float hotbarX = Math.round((width - hotbarW) / 2f);
        float hotbarY = 8f * scale;

        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();

        // 1. Hotbar background
        batch.draw(hotbarRegion, hotbarX, hotbarY, hotbarW, hotbarH);

        // 2. Slot block icons + White stack count numbers
        float iconSize = 14f * scale;
        for (int i = 0; i < Player.HOTBAR_SIZE; i++) {
            BlockType type = player.hotbarBlocks[i];
            int count = player.hotbarCounts[i];

            if (type != null && type != BlockType.AIR && count > 0) {
                int tile = type.sideTile;
                int tx = (tile % TextureAtlas.ATLAS_TILES) * TextureAtlas.TILE_SIZE;
                int ty = (tile / TextureAtlas.ATLAS_TILES) * TextureAtlas.TILE_SIZE;
                TextureRegion icon = new TextureRegion(blockAtlasTexture, tx, ty, TextureAtlas.TILE_SIZE, TextureAtlas.TILE_SIZE);

                float slotCenterX = hotbarX + (3f + i * 20f + 8f) * scale;
                float slotCenterY = hotbarY + (3f + 8f) * scale;
                batch.draw(icon, slotCenterX - iconSize / 2f, slotCenterY - iconSize / 2f, iconSize, iconSize);

                if (count > 1) {
                    float numRightX = hotbarX + (3f + i * 20f + 17f) * scale;
                    float numBottomY = hotbarY + 2f * scale;
                    drawNumberRightAligned(count, numRightX, numBottomY, Math.max(1, Math.round(scale * 0.65f)));
                }
            }
        }

        // 3. Active slot selector
        float selX = hotbarX + (player.selectedSlot * 20f - 1f) * scale;
        float selY = hotbarY - 1f * scale;
        batch.draw(selectorRegion, selX, selY, 24f * scale, 24f * scale);

        // 4. XP Bar
        float xpY = hotbarY + hotbarH + 3f * scale;
        batch.draw(xpEmptyRegion, hotbarX, xpY, 182f * scale, 5f * scale);

        int filledWidthPx = Math.max(0, Math.min(182, Math.round(182f * player.xpProgress)));
        if (filledWidthPx > 0) {
            TextureRegion xpFillCropped = new TextureRegion(xpFullBaseRegion, 0, 0, filledWidthPx, 5);
            batch.draw(xpFillCropped, hotbarX, xpY, filledWidthPx * scale, 5f * scale);
        }

        if (player.xpLevel > 0) {
            drawNumberCentered(player.xpLevel, width / 2f, xpY + 2f * scale, scale);
        }

        // 5. Health Hearts (Left)
        float statusRowY = xpY + 7f * scale;
        float iconStep = 8f * scale;
        float iconDim = 9f * scale;

        for (int i = 0; i < 10; i++) {
            float hx = hotbarX + i * iconStep;
            TextureRegion reg = heartEmpty;
            if (player.health >= (i + 1) * 2) reg = heartFull;
            else if (player.health == i * 2 + 1) reg = heartHalf;
            batch.draw(reg, hx, statusRowY, iconDim, iconDim);
        }

        // 6. Hunger Drumsticks / Cosciotti (Right)
        for (int i = 0; i < 10; i++) {
            float fx = hotbarX + hotbarW - iconDim - i * iconStep;
            TextureRegion reg = hungerEmpty;
            if (player.hunger >= (i + 1) * 2) reg = hungerFull;
            else if (player.hunger == i * 2 + 1) reg = hungerHalf;
            batch.draw(reg, fx, statusRowY, iconDim, iconDim);
        }

        // 7. Armor Shields (hidden when 0)
        if (player.armor > 0) {
            float armorY = statusRowY + 10f * scale;
            for (int i = 0; i < 10; i++) {
                float ax = hotbarX + i * iconStep;
                TextureRegion reg = armorEmpty;
                if (player.armor >= (i + 1) * 2) reg = armorFull;
                else if (player.armor == i * 2 + 1) reg = armorHalf;
                batch.draw(reg, ax, armorY, iconDim, iconDim);
            }
        }

        batch.end();
        drawCrosshair(width, height, scale);
    }

    private void drawNumberRightAligned(int value, float rightX, float y, int scale) {
        String text = String.valueOf(value);
        float digitW = 7f * scale;
        float digitH = 9f * scale;
        float startX = rightX - text.length() * digitW;

        batch.setColor(Color.WHITE);
        for (int i = 0; i < text.length(); i++) {
            int d = text.charAt(i) - '0';
            if (d >= 0 && d <= 9) {
                batch.draw(whiteDigits[d], startX + i * digitW, y, digitW, digitH);
            }
        }
    }

    private void drawNumberCentered(int value, float centerX, float y, int scale) {
        String text = String.valueOf(value);
        float digitW = 7f * scale;
        float digitH = 9f * scale;
        float startX = Math.round(centerX - (text.length() * digitW) / 2f);

        for (int i = 0; i < text.length(); i++) {
            int d = text.charAt(i) - '0';
            if (d >= 0 && d <= 9) {
                batch.draw(digits[d], startX + i * digitW, y, digitW, digitH);
            }
        }
    }

    private void drawCrosshair(int width, int height, int scale) {
        crosshairRenderer.setProjectionMatrix(viewport.getCamera().combined);
        crosshairRenderer.begin(ShapeRenderer.ShapeType.Filled);
        crosshairRenderer.setColor(new Color(0.95f, 0.95f, 0.95f, 0.9f));
        float cx = width / 2f;
        float cy = height / 2f;
        float arm = 5f * scale;
        float thick = Math.max(2f, scale);
        crosshairRenderer.rect(cx - arm, cy - thick / 2f, arm * 2f, thick);
        crosshairRenderer.rect(cx - thick / 2f, cy - arm, thick, arm * 2f);
        crosshairRenderer.end();
    }
    @Override
    public void dispose() {
        batch.dispose();
        crosshairRenderer.dispose();
        hudTexture.dispose();
        whiteDigitsTexture.dispose();
    }
}
