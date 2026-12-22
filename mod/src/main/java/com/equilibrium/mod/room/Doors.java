package com.equilibrium.mod.room;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

/** Anything with an "open" property, looked up by name: pack mods bring their own. */
final class Doors {
    private Doors() {}

    static boolean canOpen(BlockState s) { return property(s) != null; }

    static boolean isOpen(BlockState s) {
        Property<?> p = property(s);
        return p != null && s.getValue(p).toString().equals("true");
    }

    private static Property<?> property(BlockState s) {
        for (Property<?> p : s.getProperties()) if (p.getName().equals("open")) return p;
        return null;
    }
}
