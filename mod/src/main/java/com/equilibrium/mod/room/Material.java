package com.equilibrium.mod.room;

/**
 * What a wall block does.
 *
 * @param u        heat it lets through per face, low = insulating
 * @param c        heat it stores
 * @param airtight stops air even where it does not fill the block, like a glass pane
 */
public record Material(double u, double c, boolean airtight) {}
