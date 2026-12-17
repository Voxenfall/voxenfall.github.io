package com.game.voxenfall.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.utils.Disposable;

/** Runtime atlas loader shared by Desktop and GWT. */
public class TextureAtlas implements Disposable {
    public static final int TILE_SIZE = 16;
    public static final int ATLAS_TILES = 8;
    public static final int ATLAS_SIZE = TILE_SIZE * ATLAS_TILES;
    public final Texture texture;

    public TextureAtlas() {
        texture = new Texture(Gdx.files.internal("blocks_atlas.png"));
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        texture.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.ClampToEdge);
    }
    public float getU(int tileIndex) { return (tileIndex % ATLAS_TILES) / (float) ATLAS_TILES; }
    public float getV(int tileIndex) { return (tileIndex / ATLAS_TILES) / (float) ATLAS_TILES; }
    public float getTileUVSize() { return 1f / ATLAS_TILES; }
    public float getUvInset() { return 0.5f / ATLAS_SIZE; }
    @Override public void dispose() { texture.dispose(); }
}
