package com.equilibrium.mod.room;

import com.equilibrium.mod.Equilibrium;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

/**
 * Values for groups of blocks: {@code data/<ns>/equilibrium/<folder>/<name>.json}. A block belongs to a group by the block tag
 * {@code <ns>:<folder>/<name>}, else by the file's "names" (a pattern found in the block's path), else by its "sounds" (break sound ids).
 * If several groups match in the same way, the alphabetically first one wins.
 */
final class BlockGroups<T> {
    private record Group<T>(ResourceLocation id, TagKey<Block> tag, Optional<Pattern> names, List<ResourceLocation> sounds, T value) {}

    private record Match(Optional<String> names, List<ResourceLocation> sounds) {
        static final Codec<Match> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.optionalFieldOf("names").forGetter(Match::names),
                ResourceLocation.CODEC.listOf().optionalFieldOf("sounds", List.of()).forGetter(Match::sounds)).apply(i, Match::new));
    }

    private final String folder;
    private final Function<ResourceLocation, Codec<T>> codec;
    private List<Group<T>> groups = List.of();
    private final Map<Block, Optional<T>> known = new IdentityHashMap<>();

    /** @param codec for the file's values, given the group's id */
    BlockGroups(String name, Function<ResourceLocation, Codec<T>> codec) {
        this.folder = "equilibrium/" + name;
        this.codec = codec;
        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
            @Override public ResourceLocation getFabricId() { return Equilibrium.id(name); }
            @Override public void onResourceManagerReload(ResourceManager manager) { load(name, manager); }
        });
        CommonLifecycleEvents.TAGS_LOADED.register((registries, client) -> { if (!client) forget(); });
    }

    /** Null if no group has the block. Server thread only. */
    T of(Block block) {
        Optional<T> t = known.get(block);
        if (t == null) known.put(block, t = find(block));
        return t.orElse(null);
    }

    private Optional<T> find(Block block) {
        String path = BuiltInRegistries.BLOCK.getKey(block).getPath();
        ResourceLocation sound = block.defaultBlockState().getSoundType().getBreakSound().getLocation();
        return first(g -> block.defaultBlockState().is(g.tag))
                .or(() -> first(g -> g.names.isPresent() && g.names.get().matcher(path).find()))
                .or(() -> first(g -> g.sounds.contains(sound)));
    }

    private Optional<T> first(Predicate<Group<T>> p) { return groups.stream().filter(p).findFirst().map(Group::value); }

    private void load(String name, ResourceManager manager) {
        List<Group<T>> found = new ArrayList<>();
        manager.listResources(folder, id -> id.getPath().endsWith(".json")).forEach((file, resource) -> {
            ResourceLocation id = file.withPath(file.getPath().substring(folder.length() + 1, file.getPath().length() - ".json".length()));
            try (Reader in = resource.openAsReader()) {
                JsonElement json = JsonParser.parseReader(in);
                Match m = Match.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
                found.add(new Group<>(id, TagKey.create(Registries.BLOCK, id.withPrefix(name + "/")), m.names.map(Pattern::compile), m.sounds, codec.apply(id).parse(JsonOps.INSTANCE, json).getOrThrow()));
            } catch (Exception e) {
                Equilibrium.LOG.error("Skipped {}: {}", file, e.getMessage());
            }
        });
        found.sort(Comparator.comparing(Group::id));
        groups = List.copyOf(found);
        forget();
    }

    private void forget() {
        known.clear();
        Traits.forget();
    }
}
