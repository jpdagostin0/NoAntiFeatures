package io.github.jpdagostin0.noantifeatures.client

import io.github.jpdagostin0.noantifeatures.config.ConfigManager
import io.github.jpdagostin0.noantifeatures.config.NoAntiFeaturesConfig
import me.shedaniel.clothconfig2.api.ConfigBuilder
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component

/** Cloth Config screen; only touch this class after checking Cloth Config is loaded. */
object ConfigScreen {
    fun create(parent: Screen?): Screen {
        val config = ConfigManager.config
        val defaults = NoAntiFeaturesConfig()

        val builder = ConfigBuilder.create()
            .setParentScreen(parent)
            .setTitle(Component.translatable("config.noantifeatures.title"))
            .setSavingRunnable(ConfigManager::save)
        val entries = builder.entryBuilder()

        builder.getOrCreateCategory(Component.translatable("config.noantifeatures.category.general"))
            .addEntry(
                entries.startBooleanToggle(Component.translatable("config.noantifeatures.enabled"), config.enabled)
                    .setDefaultValue(defaults.enabled)
                    .setTooltip(Component.translatable("config.noantifeatures.enabled.tooltip"))
                    .setSaveConsumer { config.enabled = it }
                    .build(),
            )

        return builder.build()
    }
}
