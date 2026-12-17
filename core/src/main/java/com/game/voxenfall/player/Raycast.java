package com.game.voxenfall.player;

import com.badlogic.gdx.math.Vector3;
import com.game.voxenfall.world.World;

public class Raycast {
    public static class HitResult {
        public final int blockX, blockY, blockZ;
        public final int placeX, placeY, placeZ;

        public HitResult(int blockX, int blockY, int blockZ, int placeX, int placeY, int placeZ) {
            this.blockX = blockX;
            this.blockY = blockY;
            this.blockZ = blockZ;
            this.placeX = placeX;
            this.placeY = placeY;
            this.placeZ = placeZ;
        }
    }

    public static HitResult cast(World world, Vector3 origin, Vector3 direction, float maxDistance) {
        float stepSize = 0.015f;
        Vector3 step = new Vector3(direction).nor().scl(stepSize);
        Vector3 current = new Vector3(origin);

        int prevX = (int) Math.floor(current.x);
        int prevY = (int) Math.floor(current.y);
        int prevZ = (int) Math.floor(current.z);

        float traveled = 0f;
        while (traveled <= maxDistance) {
            current.add(step);
            traveled += stepSize;

            int bx = (int) Math.floor(current.x);
            int by = (int) Math.floor(current.y);
            int bz = (int) Math.floor(current.z);

            if (bx != prevX || by != prevY || bz != prevZ) {
                if (world.isSolid(bx, by, bz)) {
                    return new HitResult(bx, by, bz, prevX, prevY, prevZ);
                }
                prevX = bx;
                prevY = by;
                prevZ = bz;
            }
        }
        return null;
    }
}
