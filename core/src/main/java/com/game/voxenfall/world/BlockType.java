package com.game.voxenfall.world;

/**
 * Blocks backed by texture data found in the project's assets/*.gltf files.
 * IDs 13 and 14 are intentionally unused: they belonged to removed, non-existent plants.
 */
public enum BlockType {
    AIR((byte) 0, false, false, false, false, 0, 0, 0),
    GRASS((byte) 1, true, false, false, false, 0, 1, 2),
    COBBLESTONE((byte) 2, true, false, false, false, 3, 3, 3),
    DIRT((byte) 3, true, false, false, false, 2, 2, 2),
    OAK_LOG((byte) 4, true, false, false, false, 4, 5, 4),
    OAK_LEAVES((byte) 5, true, false, false, false, 6, 6, 6),
    WOOL((byte) 6, true, false, false, false, 7, 7, 7),
    WATER((byte) 7, false, true, false, false, 8, 8, 8),
    STONE((byte) 8, true, false, false, false, 9, 9, 9),
    SAND((byte) 9, true, false, true, false, 10, 10, 10),
    GRAVEL((byte) 10, true, false, true, false, 11, 11, 11),
    LAVA((byte) 11, false, true, false, false, 12, 12, 12),
    SEAGRASS((byte) 12, false, false, false, true, 13, 13, 13),

    // Original glTF uses two texture regions (left and right halves) for this plant.
    KELP_CLUSTER((byte) 15, false, false, false, true, 14, 14, 14, 15),

    OAK_PLANKS((byte) 16, true, false, false, false, 16, 16, 16),
    GLASS((byte) 17, true, false, false, false, 17, 17, 17),
    CRAFTING_TABLE((byte) 18, true, false, false, false, 18, 19, 18),
    FURNACE((byte) 19, true, false, false, false, 20, 21, 20),
    LIT_FURNACE((byte) 20, true, false, false, false, 22, 23, 22),
    COAL_ORE((byte) 21, true, false, false, false, 24, 24, 24),
    COPPER_ORE((byte) 22, true, false, false, false, 25, 25, 25),
    IRON_ORE((byte) 23, true, false, false, false, 26, 26, 26),
    GOLD_ORE((byte) 24, true, false, false, false, 27, 27, 27),
    REDSTONE_ORE((byte) 25, true, false, false, false, 28, 28, 28),
    LAPIS_LAZULI_ORE((byte) 26, true, false, false, false, 29, 29, 29),
    DIAMOND_ORE((byte) 27, true, false, false, false, 30, 30, 30),
    EMERALD_ORE((byte) 28, true, false, false, false, 31, 31, 31);

    public final byte id;
    public final boolean solid;
    public final boolean liquid;
    public final boolean gravityAffected;
    public final boolean crossPlant;
    public final int topTile;
    public final int sideTile;
    public final int bottomTile;
    public final int alternateSideTile;

    BlockType(byte id, boolean solid, boolean liquid, boolean gravityAffected, boolean crossPlant,
              int topTile, int sideTile, int bottomTile) {
        this(id, solid, liquid, gravityAffected, crossPlant, topTile, sideTile, bottomTile, sideTile);
    }

    BlockType(byte id, boolean solid, boolean liquid, boolean gravityAffected, boolean crossPlant,
              int topTile, int sideTile, int bottomTile, int alternateSideTile) {
        this.id = id;
        this.solid = solid;
        this.liquid = liquid;
        this.gravityAffected = gravityAffected;
        this.crossPlant = crossPlant;
        this.topTile = topTile;
        this.sideTile = sideTile;
        this.bottomTile = bottomTile;
        this.alternateSideTile = alternateSideTile;
    }

    public static BlockType fromId(byte id) {
        for (BlockType type : values()) {
            if (type.id == id) return type;
        }
        return AIR;
    }
}
