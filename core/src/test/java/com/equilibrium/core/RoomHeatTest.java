package com.equilibrium.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.equilibrium.core.RoomHeat.Conditions;
import java.util.Collections;
import java.util.List;
import java.util.function.DoubleUnaryOperator;
import org.junit.jupiter.api.Test;

/** The tables of spec section 4: a 7 x 7 x 3 room with 133 outer faces and 49 on the ground. */
class RoomHeatTest {
    private record Mat(String name, double u, double c) {}

    private static final Mat WOOD = new Mat("wood", 0.35, 1), STONE = new Mat("stone", 1, 16), MUD = new Mat("mud", 0.7, 14), LINED = new Mat("lined", 1 / (1 + 1 / 0.35), 16.5);
    private static final List<Mat> ALL = List.of(WOOD, STONE, MUD, LINED);
    private static final Pull FIRE = Pull.to(16, 60), PACKED = Pull.to(3, 0), BLUE = Pull.to(6, 0);
    private static final int OUTER = 133, FLOOR = 49, FACES = OUTER + FLOOR;

    private static Conditions at(Mat m, double t, double mean, double amplitude, List<Pull> fires, List<Pull> coolers, double ground, int openings) {
        double outside = mean + amplitude * Math.cos(2 * Math.PI * (t - 15) / 24), sun = amplitude == 0 ? 0 : RoomHeat.sun((t % 24 + 24) % 24, true);
        return new Conditions(Pull.to(RoomHeat.OPENING * openings, outside), Pull.to(m.u * OUTER, outside + sun).plus(Pull.to(RoomHeat.GROUND * FLOOR, ground)), fires, coolers);
    }

    /** Air of the last of 14 days, by hour. */
    private static DoubleUnaryOperator day(Mat m, double mean, double amplitude, List<Pull> fires, List<Pull> coolers, double ground, int openings) {
        double h = 0.05, walls = mean;
        double[] air = new double[480];
        for (int i = 0; i < 480 * 14; i++) {
            Conditions c = at(m, (i + 0.5) * h, mean, amplitude, fires, coolers, ground, openings);
            walls = RoomHeat.walls(FACES, m.c * FACES, walls, c, h);
            air[i % 480] = RoomHeat.air(FACES, walls, c);
        }
        return hour -> air[(int) (hour / h)];
    }

    private static double peak(DoubleUnaryOperator day) {
        double max = -999;
        for (double h = 0; h < 24; h += 0.05) max = Math.max(max, day.applyAsDouble(h));
        return max;
    }

    private static double settledAir(int outer, Mat m, double outside, List<Pull> coolers, int openings) {
        Conditions c = new Conditions(Pull.to(RoomHeat.OPENING * openings, outside), Pull.to(m.u * outer, outside), List.of(), coolers);
        double walls = outside;
        for (int i = 0; i < 4000; i++) walls = RoomHeat.walls(outer, m.c * outer, walls, c, 1);
        return RoomHeat.air(outer, walls, c);
    }

    @Test void summerPeak() {
        double[] want = {32.0, 28.6, 27.8, 25.0};
        for (int i = 0; i < 4; i++) assertEquals(want[i], peak(day(ALL.get(i), 26, 8, List.of(), List.of(), 13, 0)), 0.3, ALL.get(i).name);
    }

    @Test void winterNight() {
        double[][] want = {{-2.3, 14.0, 23.6, 11.3}, {1.2, 10.9, 17.9, 9.6}, {1.6, 13.0, 20.6, 11.4}, {3.4, 20.9, 30.2, 17.7}};
        for (int i = 0; i < 4; i++) for (int k = 0; k < 4; k++)
            assertEquals(want[i][k], day(ALL.get(i), -1, 8, Collections.nCopies(k == 3 ? 1 : k, FIRE), List.of(), 13, k == 3 ? 2 : 0).applyAsDouble(3), 0.3, ALL.get(i).name + " " + k);
    }

    @Test void desertPeak() {
        Pull water = Pull.to(3, RoomHeat.water(27, 0.1));
        List<List<Pull>> coolers = List.of(List.of(), List.of(water, water), List.of(PACKED), Collections.nCopies(4, PACKED), List.of(BLUE), Collections.nCopies(4, BLUE));
        double[][] want = {{37.7, 35.4, 35.4, 30.0, 33.4, 24.9}, {31.1, 30.2, 30.0, 27.2, 29.0, 24.2}, {30.6, 29.5, 29.3, 26.1, 28.1, 22.7}};
        for (int i = 0; i < 3; i++) for (int k = 0; k < 6; k++)
            assertEquals(want[i][k], peak(day(ALL.get(i), 27, 12, List.of(), coolers.get(k), 27, 0)), 0.3, ALL.get(i).name + " " + k);
    }

    @Test void netherShelter() {
        assertEquals(22.1, settledAir(54, WOOD, 60, Collections.nCopies(4, BLUE), 0), 0.1);
        assertEquals(28.7, settledAir(54, WOOD, 60, Collections.nCopies(4, BLUE), 2), 0.1);
        assertEquals(26.0, settledAir(110, STONE, 60, Collections.nCopies(12, BLUE), 0), 0.1);
    }

    @Test void iceNeverWarms() {
        assertEquals(settledAir(OUTER, WOOD, -32, List.of(), 0), settledAir(OUTER, WOOD, -32, Collections.nCopies(4, BLUE), 0), 1e-9);
    }

    @Test void fireNeverCools() {
        Pull out = Pull.to(40, 74);
        assertEquals(74, RoomHeat.air(100, 74, new Conditions(Pull.NONE, out, List.of(FIRE), List.of())), 1e-9);
        assertEquals(74, RoomHeat.walls(100, 100, 74, new Conditions(Pull.NONE, out, List.of(FIRE), List.of()), 5), 1e-9);
    }

    @Test void hourStepsEqualMinuteSteps() {
        for (Mat m : ALL) for (List<Pull> fires : List.of(List.<Pull>of(), List.of(FIRE))) {
            double hourly = 20, minutely = 20;
            for (int i = 0; i < 72; i++) hourly = RoomHeat.walls(FACES, m.c * FACES, hourly, at(m, i + 0.5, -1, 8, fires, List.of(), 13, 0), 1);
            for (int i = 0; i < 72 * 60; i++) minutely = RoomHeat.walls(FACES, m.c * FACES, minutely, at(m, (i + 0.5) / 60, -1, 8, fires, List.of(), 13, 0), 1 / 60.0);
            assertEquals(minutely, hourly, 0.1, m.name + fires.size());
        }
    }

    @Test void sealedRoomKeepsItsHeat() {
        Conditions none = new Conditions(Pull.NONE, Pull.NONE, List.of(), List.of());
        assertEquals(19, RoomHeat.walls(110, 110, 19, none, 72), 1e-9);
        assertEquals(19, RoomHeat.air(110, 19, none), 1e-9);
        assertEquals(12, RoomHeat.settled(110, none, 12), 1e-9);
    }

    @Test void settledIsWhereTheWallsEnd() {
        Conditions c = at(STONE, 0, -5, 0, List.of(FIRE), List.of(), 13, 2), quiet = at(STONE, 0, -5, 0, List.of(), List.of(), 13, 2);
        double walls = 30;
        for (int i = 0; i < 4000; i++) walls = RoomHeat.walls(FACES, 16 * FACES, walls, quiet, 1);
        assertEquals(walls, RoomHeat.settled(FACES, c, 99), 0.01);
        assertTrue(RoomHeat.walls(FACES, 16 * FACES, walls, c, 1) > walls);
    }
}
