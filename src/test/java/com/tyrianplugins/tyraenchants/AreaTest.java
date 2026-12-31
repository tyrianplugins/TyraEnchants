package com.tyrianplugins.tyraenchants;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.tyrianplugins.tyraenchants.Area.Offset;
import java.util.HashSet;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.function.ToIntFunction;
import org.bukkit.Axis;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AreaTest {

    private static final int NO_FLOOR = Integer.MIN_VALUE;

    private static void range(final List<Offset> area, final ToIntFunction<Offset> part, final int low, final int high) {
        final IntSummaryStatistics seen = area.stream().mapToInt(part).summaryStatistics();
        assertEquals(low, seen.getMin());
        assertEquals(high, seen.getMax());
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 3, 4, 6, 9})
    void hasTheWholeSquareExceptTheMinedBlock(final int size) {
        for (final Axis facing : Axis.values()) {
            final List<Offset> area = Area.around(facing, size, 0.2, 0.7, 0.4, NO_FLOOR);
            assertEquals(size * size - 1, area.size());
            assertEquals(area.size(), new HashSet<>(area).size());
            assertFalse(area.contains(new Offset(0, 0, 0)));
        }
    }

    @Test
    void isFlatOnTheHitSide() {
        range(Area.around(Axis.X, 3, 0, 0, 0, NO_FLOOR), Offset::x, 0, 0);
        range(Area.around(Axis.Y, 3, 0, 0, 0, NO_FLOOR), Offset::y, 0, 0);
        range(Area.around(Axis.Z, 3, 0, 0, 0, NO_FLOOR), Offset::z, 0, 0);
    }

    @Test
    void evenSizesGrowToTheSideThatWasHit() {
        range(Area.around(Axis.Z, 4, 0.9, 0.1, 0, NO_FLOOR), Offset::x, -1, 2);
        range(Area.around(Axis.Z, 4, 0.9, 0.1, 0, NO_FLOOR), Offset::y, -2, 1);
        range(Area.around(Axis.Y, 6, 0.1, 0, 0.9, NO_FLOOR), Offset::x, -3, 2);
        range(Area.around(Axis.Y, 6, 0.1, 0, 0.9, NO_FLOOR), Offset::z, -2, 3);
    }

    @Test
    void wallsStopAtTheFeet() {
        range(Area.around(Axis.X, 6, 0, 0.1, 0, -1), Offset::y, -1, 4);
        range(Area.around(Axis.X, 3, 0, 0.1, 0, 0), Offset::y, 0, 2);
        range(Area.around(Axis.X, 3, 0, 0.1, 0, -5), Offset::y, -1, 1);
        range(Area.around(Axis.X, 3, 0, 0.1, 0, 1), Offset::y, -1, 1); // the block is below the feet
    }
}
