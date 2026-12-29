package com.equilibrium.mod.water;

import com.equilibrium.core.WaterQuality;
import com.equilibrium.mod.Equilibrium;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * What kind of water each cauldron holds, saved with its chunk. Dirty ones are not stored. Water that appears in a cauldron counts as the open water of
 * that place unless we know better (rain, bottles), so no bucket, drip or other mod can clean water.
 */
public final class CauldronWater {
    private CauldronWater() {}

    private static final Codec<Long> KEY = Codec.STRING.comapFlatMap(s -> {
        try {
            return DataResult.success(Long.parseLong(s));
        } catch (NumberFormatException e) {
            return DataResult.error(() -> "Not a position: " + s);
        }
    }, l -> Long.toString(l));

    /** Never changed in place, so the chunk knows when to save. */
    private static final AttachmentType<Map<Long, WaterQuality>> TYPE = AttachmentRegistry.createPersistent(Equilibrium.id("cauldron_water"), Codec.unboundedMap(KEY, Water.QUALITY_CODEC));

    /** Loads the class, which registers the attachment. */
    static void register() {}

    public static WaterQuality get(ServerLevel level, BlockPos pos) {
        LevelChunk chunk = loaded(level, pos);
        return chunk == null ? WaterQuality.DIRTY : chunk.getAttachedOrElse(TYPE, Map.of()).getOrDefault(pos.asLong(), WaterQuality.DIRTY);
    }

    /** Never loads a chunk: this is reached while the world is being made. */
    private static LevelChunk loaded(ServerLevel level, BlockPos pos) { return level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4); }

    static void set(ServerLevel level, BlockPos pos, WaterQuality q) {
        if (get(level, pos) == q) return;
        LevelChunk chunk = loaded(level, pos);
        if (chunk == null) return;
        Map<Long, WaterQuality> m = new HashMap<>(chunk.getAttachedOrElse(TYPE, Map.of()));
        if (q == WaterQuality.DIRTY) m.remove(pos.asLong());
        else m.put(pos.asLong(), q);
        if (m.isEmpty()) chunk.removeAttached(TYPE);
        else chunk.setAttached(TYPE, m);
    }

    static int level(BlockState s) { return s.is(Blocks.WATER_CAULDRON) ? s.getValue(LayeredCauldronBlock.LEVEL) : 0; }

    /** Called for every changed block. */
    public static void changed(ServerLevel level, BlockPos pos, BlockState old, BlockState now) {
        boolean was = old.is(Blocks.WATER_CAULDRON), is = now.is(Blocks.WATER_CAULDRON);
        if (!was && !is) return;
        if (!is) set(level, pos, WaterQuality.DIRTY);
        else if (level(now) > level(old)) set(level, pos, was ? WaterQuality.worst(get(level, pos), WaterSources.at(level, pos)) : WaterSources.at(level, pos));
    }

    /** Runs something that may add water of a known kind. */
    public static void adding(Level l, BlockPos pos, WaterQuality q, Runnable change) {
        if (!(l instanceof ServerLevel level)) { change.run(); return; }
        int before = level(level.getBlockState(pos));
        WaterQuality mixed = before == 0 ? q : WaterQuality.worst(get(level, pos), q);
        change.run();
        if (level(level.getBlockState(pos)) > before) set(level, pos, mixed);
    }
}
