package com.equilibrium.mod.test;

import com.equilibrium.mod.ClientSettings;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** Reading and writing the player's own settings: a broken file never stops the game. */
public final class ClientSettingsGameTest implements FabricGameTest {
    private static ClientSettings read(String text) throws IOException {
        Path f = Files.createTempFile("equilibrium", ".json");
        try {
            Files.writeString(f, text);
            ClientSettings s = ClientSettings.load(f);
            if (!Files.readString(f).equals(text)) throw new IllegalStateException("loading changed the file");
            return s;
        } finally { Files.delete(f); }
    }

    private static void same(GameTestHelper h, ClientSettings s, int effects, boolean sounds, boolean exact, String what) {
        h.assertTrue(s.screenEffects() == effects && s.sounds() == sounds && s.exactNumbers() == exact, what + ": " + s.screenEffects() + ", " + s.sounds() + ", " + s.exactNumbers());
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void defaults(GameTestHelper h) throws IOException {
        same(h, ClientSettings.load(Path.of("no", "such", "file.json")), 100, true, true, "no file");
        same(h, read("{}"), 100, true, true, "empty");
        same(h, read("{\"later\": 3, \"sounds\": false}"), 100, false, true, "an unknown key");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void roundTrip(GameTestHelper h) throws IOException {
        Path dir = Files.createTempDirectory("equilibrium"), f = dir.resolve("config").resolve("client.json");
        ClientSettings s = ClientSettings.load(f);
        s.setScreenEffects(35);
        s.setSounds(false);
        s.setExactNumbers(false);
        s.save();
        same(h, ClientSettings.load(f), 35, false, false, "after saving");
        Files.delete(f);
        Files.delete(f.getParent());
        Files.delete(dir);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void clamps(GameTestHelper h) throws IOException {
        same(h, read("{\"screen_effects\": 250}"), 100, true, true, "250");
        same(h, read("{\"screen_effects\": -1}"), 0, true, true, "-1");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void broken(GameTestHelper h) throws IOException {
        for (String text : new String[]{"", "{", "[1]", "null", "hello"}) same(h, read(text), 100, true, true, "'" + text + "'");
        same(h, read("{\"screen_effects\": \"much\", \"sounds\": 5, \"exact_numbers\": false}"), 100, true, false, "wrong types");
        same(h, read("{\"screen_effects\": [], \"sounds\": null}"), 100, true, true, "lists and nothing");
        h.succeed();
    }
}
