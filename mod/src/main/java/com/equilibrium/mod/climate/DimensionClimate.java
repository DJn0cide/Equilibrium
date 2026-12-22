package com.equilibrium.mod.climate;

import com.equilibrium.mod.Equilibrium;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * Fixed climate of a whole dimension: {@code data/<namespace>/equilibrium/dimension/<path>.json}, named after the dimension's id.
 *
 * @param hotFloor body temperature nobody stays below for good, or NaN
 */
record DimensionClimate(double temperature, double humidity, double hotFloor, boolean dayCycle) {
    static final Codec<DimensionClimate> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.doubleRange(-100, 200).fieldOf("temperature").forGetter(DimensionClimate::temperature),
            Codec.doubleRange(0, 1).fieldOf("humidity").forGetter(DimensionClimate::humidity),
            Codec.DOUBLE.optionalFieldOf("hot_floor", Double.NaN).forGetter(DimensionClimate::hotFloor),
            Codec.BOOL.optionalFieldOf("day_cycle", false).forGetter(DimensionClimate::dayCycle)
    ).apply(i, DimensionClimate::new));

    private static final String FOLDER = "equilibrium/dimension";
    private static volatile Map<ResourceLocation, DimensionClimate> all = Map.of();

    /** The file for a dimension, or null. */
    static DimensionClimate get(ResourceLocation dimension) { return all.get(dimension); }

    static void register() {
        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
            @Override public ResourceLocation getFabricId() { return Equilibrium.id("dimension"); }
            @Override public void onResourceManagerReload(ResourceManager manager) { load(manager); }
        });
    }

    private static void load(ResourceManager manager) {
        Map<ResourceLocation, DimensionClimate> found = new HashMap<>();
        manager.listResources(FOLDER, id -> id.getPath().endsWith(".json")).forEach((file, resource) -> {
            String path = file.getPath().substring(FOLDER.length() + 1, file.getPath().length() - ".json".length());
            try (Reader in = resource.openAsReader()) {
                found.put(file.withPath(path), CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(in)).getOrThrow());
            } catch (Exception e) {
                Equilibrium.LOG.error("Skipped dimension climate {}: {}", file, e.getMessage());
            }
        });
        all = Map.copyOf(found);
    }
}
