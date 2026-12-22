package com.equilibrium.mod.room;

/**
 * A room in numbers, for {@link com.equilibrium.core.RoomHeat}.
 *
 * @param cells    air blocks
 * @param faces    wall faces toward the room, doors included
 * @param heat     sum of c over all faces
 * @param wallOut  sum of u over the faces with the outdoors behind them
 * @param ground   faces against solid ground
 * @param openings outdoor cells the room is open to
 */
public record RoomShape(int cells, int faces, double heat, double wallOut, int ground, int openings) {}
