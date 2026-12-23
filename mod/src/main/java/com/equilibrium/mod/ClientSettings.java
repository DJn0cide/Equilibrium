package com.equilibrium.mod;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Predicate;

/** What one player sees and hears, in {@code config/equilibrium-client.json}. Kept free of client classes, so the server tests reach it. */
public final class ClientSettings {
    private static final int MAX = 100;

    private final Path file;
    private int screenEffects = MAX;
    private boolean sounds = true, exactNumbers = true;

    private ClientSettings(Path file) { this.file = file; }

    /** Whatever is missing or broken gets its default; the file stays as it is until {@link #save}. */
    public static ClientSettings load(Path file) {
        ClientSettings s = new ClientSettings(file);
        if (!Files.exists(file)) return s;
        try {
            if (!(JsonParser.parseString(Files.readString(file)) instanceof JsonObject o)) throw new JsonParseException("no object");
            JsonPrimitive effects = value(o, "screen_effects", JsonPrimitive::isNumber), sounds = value(o, "sounds", JsonPrimitive::isBoolean), exact = value(o, "exact_numbers", JsonPrimitive::isBoolean);
            if (effects != null) s.setScreenEffects((int) Math.clamp(effects.getAsDouble(), 0, MAX));
            if (sounds != null) s.sounds = sounds.getAsBoolean();
            if (exact != null) s.exactNumbers = exact.getAsBoolean();
        } catch (IOException | JsonParseException e) {
            Equilibrium.LOG.warn("Using the default settings, {} is not readable: {}", file, e.getMessage());
        }
        return s;
    }

    private static JsonPrimitive value(JsonObject o, String key, Predicate<JsonPrimitive> fits) {
        JsonElement e = o.get(key);
        if (e == null) return null;
        if (e instanceof JsonPrimitive p && fits.test(p)) return p;
        Equilibrium.LOG.warn("Setting {} cannot be {}, using the default", key, e);
        return null;
    }

    public void save() {
        JsonObject o = new JsonObject();
        o.addProperty("screen_effects", screenEffects);
        o.addProperty("sounds", sounds);
        o.addProperty("exact_numbers", exactNumbers);
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            Files.writeString(file, new GsonBuilder().setPrettyPrinting().create().toJson(o) + "\n");
        } catch (IOException e) {
            Equilibrium.LOG.warn("Could not save the settings to {}: {}", file, e.getMessage());
        }
    }

    /** Percent, 0 = off. */
    public int screenEffects() { return screenEffects; }

    public void setScreenEffects(int percent) { screenEffects = Math.clamp(percent, 0, MAX); }

    public boolean sounds() { return sounds; }

    public void setSounds(boolean v) { sounds = v; }

    /** Numbers in the inventory, or only words. */
    public boolean exactNumbers() { return exactNumbers; }

    public void setExactNumbers(boolean v) { exactNumbers = v; }
}
