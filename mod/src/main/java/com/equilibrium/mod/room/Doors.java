package com.equilibrium.mod.room;

import net.minecraft.world.level.block.state.BlockState;

/** Anything with an "open" property, looked up by name: pack mods bring their own. */
final class Doors {
    private Doors() {}

    static boolean canOpen(BlockState s) { return Traits.of(s).door; }

    static boolean isOpen(BlockState s) { return Traits.of(s).open; }
}
