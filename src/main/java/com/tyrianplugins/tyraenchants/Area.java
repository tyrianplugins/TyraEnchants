package com.tyrianplugins.tyraenchants;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.bukkit.Axis;

/** Which blocks around the mined one belong to the area: a square on the side that was hit. */
final class Area {

    record Offset(int x, int y, int z) {
        private int distance() {
            return this.x * this.x + this.y * this.y + this.z * this.z;
        }
    }

    private Area() {
    }

    /**
     * @param facing the direction the hit side faces
     * @param hitX   where the block was hit, 0 to 1. Even sizes have no middle block, so they grow to the side that was hit.
     * @param floor  height of the player's feet compared to the block. Walls aren't mined below it, the area moves up instead.
     *               Above 0 it is ignored, because then the player digs down on purpose.
     * @return the nearest first, without the mined block itself
     */
    static List<Offset> around(final Axis facing, final int size, final double hitX, final double hitY, final double hitZ, final int floor) {
        final int lowX = facing == Axis.X ? 0 : low(size, hitX);
        final int lowZ = facing == Axis.Z ? 0 : low(size, hitZ);
        int lowY = facing == Axis.Y ? 0 : low(size, hitY);
        if (facing != Axis.Y && floor <= 0) {
            lowY = Math.max(lowY, floor);
        }
        final int highX = facing == Axis.X ? 0 : lowX + size - 1;
        final int highY = facing == Axis.Y ? 0 : lowY + size - 1;
        final int highZ = facing == Axis.Z ? 0 : lowZ + size - 1;

        final List<Offset> result = new ArrayList<>(size * size);
        for (int x = lowX; x <= highX; x++) {
            for (int y = lowY; y <= highY; y++) {
                for (int z = lowZ; z <= highZ; z++) {
                    if (x != 0 || y != 0 || z != 0) {
                        result.add(new Offset(x, y, z));
                    }
                }
            }
        }
        result.sort(Comparator.comparingInt(Offset::distance));
        return result;
    }

    private static int low(final int size, final double hit) {
        return size % 2 == 0 && hit < 0.5 ? -size / 2 : -(size - 1) / 2;
    }
}
