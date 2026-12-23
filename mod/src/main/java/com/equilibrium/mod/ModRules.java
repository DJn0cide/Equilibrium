package com.equilibrium.mod;

import net.fabricmc.fabric.api.gamerule.v1.CustomGameRuleCategory;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleFactory;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;

/** The server settings: game rules, so each world has its own. Percentages of the normal speed or chance. */
public final class ModRules {
    private ModRules() {}

    private static final CustomGameRuleCategory CATEGORY = new CustomGameRuleCategory(Equilibrium.id("rules"),
            Component.translatable("gamerule.category.equilibrium").withStyle(ChatFormatting.BOLD, ChatFormatting.YELLOW));

    public static final GameRules.Key<GameRules.IntegerValue> THIRST_SPEED = percent("equilibriumThirstSpeed", 0, 500), BODY_SPEED = percent("equilibriumBodySpeed", 0, 500),
            ROOM_SPEED = percent("equilibriumRoomSpeed", 10, 1000), ILLNESS_CHANCE = percent("equilibriumIllnessChance", 0, 400);
    public static final GameRules.Key<GameRules.BooleanValue> DEATH = GameRuleRegistry.register("equilibriumDeath", CATEGORY, GameRuleFactory.createBooleanRule(true));

    private static GameRules.Key<GameRules.IntegerValue> percent(String name, int min, int max) { return GameRuleRegistry.register(name, CATEGORY, GameRuleFactory.createIntRule(100, min, max)); }

    /** Loads the class, which registers the rules. */
    static void register() {}

    private static double factor(Level l, GameRules.Key<GameRules.IntegerValue> rule) { return l.getGameRules().getInt(rule) / 100.0; }

    /** How fast thirst grows, 1 = normal. */
    public static double thirst(Level l) { return factor(l, THIRST_SPEED); }

    /** How fast bodies warm up and cool down; 0 keeps them at 37. */
    public static double body(Level l) { return factor(l, BODY_SPEED); }

    /** How fast walls warm up and cool down. */
    public static double room(Level l) { return factor(l, ROOM_SPEED); }

    public static double illness(Level l) { return factor(l, ILLNESS_CHANCE); }

    /** Whether cold, heat and thirst can kill. */
    public static boolean death(Level l) { return l.getGameRules().getBoolean(DEATH); }
}
