package com.equilibrium.mod.client;

import com.equilibrium.mod.ClientSettings;
import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.Component;

/** The player's own settings, behind a button in the top right corner of the game's options. The pack has no Mod Menu. */
final class SettingsScreen extends OptionsSubScreen {
    private static final Component TITLE = Component.translatable("options.equilibrium.title");
    private static final int BUTTON = 20, MARGIN = 6;

    SettingsScreen(Screen last) { super(last, Minecraft.getInstance().options, TITLE); }

    /** Also called when the window is resized, with the button still there. */
    static void register() {
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (!(screen instanceof OptionsScreen)) return;
            List<AbstractWidget> widgets = Screens.getButtons(screen);
            AbstractWidget button = widgets.stream().filter(w -> w.getMessage().equals(TITLE)).findFirst().orElse(null);
            if (button == null) {
                button = SpriteIconButton.builder(TITLE, b -> mc.setScreen(new SettingsScreen(screen)), true).width(BUTTON).sprite(BodyIcon.FINE, BodyIcon.SIZE, BodyIcon.SIZE).build();
                button.setTooltip(Tooltip.create(TITLE));
                widgets.add(button);
            }
            button.setPosition(width - BUTTON - MARGIN, MARGIN);
        });
    }

    private static <T> OptionInstance.TooltipSupplier<T> tooltip(String key) { return OptionInstance.cachedConstantTooltip(Component.translatable("options.equilibrium." + key + ".tooltip")); }

    @Override protected void addOptions() {
        ClientSettings s = EquilibriumClient.settings();
        list.addBig(new OptionInstance<>("options.equilibrium.screen_effects", tooltip("screen_effects"), (caption, v) -> Component.translatable("options.percent_value", caption, v),
                new OptionInstance.IntRange(0, 100), s.screenEffects(), s::setScreenEffects));
        list.addSmall(OptionInstance.createBoolean("options.equilibrium.sounds", tooltip("sounds"), s.sounds(), s::setSounds),
                OptionInstance.createBoolean("options.equilibrium.exact_numbers", tooltip("exact_numbers"), s.exactNumbers(), s::setExactNumbers));
    }

    @Override public void removed() { EquilibriumClient.settings().save(); }
}
