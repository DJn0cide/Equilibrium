package com.equilibrium.mod.room;

import java.util.Optional;
import net.minecraft.resources.ResourceLocation;

/**
 * A kind of block that heats or cools the room it touches.
 *
 * @param k           how strongly it pulls the air
 * @param temperature toward what (degC); empty = by evaporation, only where the block is a flowing fluid
 * @param cools       only ever cools; otherwise it only ever warms
 * @param fuelled     goes out while nobody is there
 * @param joined      touching blocks count as one
 * @param max         how many count per room
 */
public record HeatSource(ResourceLocation id, double k, Optional<Double> temperature, boolean cools, boolean fuelled, boolean joined, int max) {}
