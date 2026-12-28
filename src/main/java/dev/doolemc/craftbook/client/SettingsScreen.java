package dev.doolemc.craftbook.client;

import dev.doolemc.craftbook.CraftBookConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.Component;

/** The settings, opened from the list of mods. They apply at once and are saved when the screen closes. */
public final class SettingsScreen extends OptionsSubScreen {
    public SettingsScreen(Screen parent) {
        super(parent, Minecraft.getInstance().options, Component.translatable("doolemc_craftbook.settings"));
    }

    @Override
    protected void addOptions() {
        CraftBookConfig config = CraftBookClient.config();
        list.addBig(OptionInstance.createBoolean("doolemc_craftbook.settings.list",
                OptionInstance.cachedConstantTooltip(Component.translatable("doolemc_craftbook.settings.list.tooltip", Keys.list().getTranslatedKeyMessage())),
                config.list(), config::setList));
        list.addBig(OptionInstance.createBoolean("doolemc_craftbook.settings.ticks",
                OptionInstance.cachedConstantTooltip(Component.translatable("doolemc_craftbook.settings.ticks.tooltip")),
                config.ticks(), config::setTicks));
        list.addBig(OptionInstance.createBoolean("doolemc_craftbook.settings.toasts",
                OptionInstance.cachedConstantTooltip(Component.translatable("doolemc_craftbook.settings.toasts.tooltip")),
                config.toasts(), config::setToasts));
        Button move = Button.builder(Component.translatable("doolemc_craftbook.move"), button -> minecraft.gui.setScreen(new MoveListScreen(this)))
                .width(Button.BIG_WIDTH).build();
        // Without a world there are no items yet, and nothing to put the list on.
        move.active = minecraft.level != null;
        list.addBig(move);
    }

    @Override
    public void removed() {
        super.removed();
        CraftBookClient.config().save();
    }
}
