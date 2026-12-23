package com.equilibrium.mod.item;

import com.equilibrium.mod.Equilibrium;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;

/**
 * Values for kinds of items: {@code data/<ns>/equilibrium/<folder>/<kind>.json}. An item gets its value by id ("items"), else by the item
 * tag {@code <ns>:<folder>/<kind>}, else by armour material ("materials"). If several kinds match in the same way, the alphabetically first
 * one wins. Ids that do not exist are ignored, so one file can serve mods that are not installed.
 */
public final class ItemKinds<T> {
    private record Kind<T>(ResourceLocation id, TagKey<Item> tag, List<ResourceLocation> items, List<ResourceLocation> materials, T value) {}

    private record Match(List<ResourceLocation> items, List<ResourceLocation> materials) {
        static final Codec<Match> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.listOf().optionalFieldOf("items", List.of()).forGetter(Match::items),
                ResourceLocation.CODEC.listOf().optionalFieldOf("materials", List.of()).forGetter(Match::materials)).apply(i, Match::new));
    }

    private final String folder;
    private final Function<ResourceLocation, Codec<T>> codec;
    private volatile List<Kind<T>> kinds = List.of();
    /** Worked out on first use after a reload; on the client of another server, what that server sent. */
    private volatile Map<Item, T> table;

    /** @param codec for the file's values, given the kind's id */
    ItemKinds(String name, Function<ResourceLocation, Codec<T>> codec) {
        this.folder = "equilibrium/" + name;
        this.codec = codec;
        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
            @Override public ResourceLocation getFabricId() { return Equilibrium.id(name); }
            @Override public void onResourceManagerReload(ResourceManager manager) { load(name, manager); }
        });
        CommonLifecycleEvents.TAGS_LOADED.register((registries, client) -> { if (!client) table = null; });
    }

    /** Null if no kind has the item. */
    public T of(Item item) { return table().get(item); }

    public Map<Item, T> table() {
        Map<Item, T> t = table;
        if (t == null) table = t = build();
        return t;
    }

    /** On a client: the server's values. */
    public void receive(Map<Item, T> t) { table = t; }

    /** Every id the files name, whether it exists or not. */
    public List<ResourceLocation> listed() { return kinds.stream().flatMap(k -> k.items.stream()).toList(); }

    private Map<Item, T> build() {
        Map<ResourceLocation, T> byId = new HashMap<>(), byMaterial = new HashMap<>();
        for (Kind<T> k : kinds) {
            for (ResourceLocation id : k.items) byId.putIfAbsent(id, k.value);
            for (ResourceLocation id : k.materials) byMaterial.putIfAbsent(id, k.value);
        }
        Map<Item, T> out = new IdentityHashMap<>();
        for (Item item : BuiltInRegistries.ITEM) {
            T v = byId.get(BuiltInRegistries.ITEM.getKey(item));
            if (v == null) v = tagged(item);
            if (v == null && ClothingKinds.isArmour(item) && item instanceof ArmorItem a) v = a.getMaterial().unwrapKey().map(ResourceKey::location).map(byMaterial::get).orElse(null);
            if (v != null) out.put(item, v);
        }
        return out;
    }

    private T tagged(Item item) {
        for (Kind<T> k : kinds) if (item.builtInRegistryHolder().is(k.tag)) return k.value;
        return null;
    }

    private void load(String name, ResourceManager manager) {
        List<Kind<T>> found = new ArrayList<>();
        manager.listResources(folder, id -> id.getPath().endsWith(".json")).forEach((file, resource) -> {
            ResourceLocation id = file.withPath(file.getPath().substring(folder.length() + 1, file.getPath().length() - ".json".length()));
            try (Reader in = resource.openAsReader()) {
                JsonElement json = JsonParser.parseReader(in);
                Match m = Match.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
                found.add(new Kind<>(id, TagKey.create(Registries.ITEM, id.withPrefix(name + "/")), m.items, m.materials, codec.apply(id).parse(JsonOps.INSTANCE, json).getOrThrow()));
            } catch (Exception e) {
                Equilibrium.LOG.error("Skipped {}: {}", file, e.getMessage());
            }
        });
        found.sort(Comparator.comparing(Kind::id));
        Set<ResourceLocation> seen = new HashSet<>();
        for (Kind<T> k : found) for (ResourceLocation item : k.items) if (!seen.add(item)) Equilibrium.LOG.error("{} is listed twice in {}; {} is ignored", item, folder, k.id);
        kinds = List.copyOf(found);
        table = null;
    }
}
