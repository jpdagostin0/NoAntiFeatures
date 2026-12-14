package io.github.jpdagostin0.noantifeatures.client

import io.github.jpdagostin0.noantifeatures.config.ConfigManager
import io.github.jpdagostin0.noantifeatures.features.Edition
import io.github.jpdagostin0.noantifeatures.features.Features
import io.github.jpdagostin0.noantifeatures.features.Profile
import io.github.jpdagostin0.noantifeatures.features.Toggle
import me.shedaniel.clothconfig2.api.ConfigBuilder
import net.minecraft.client.gui.screens.Screen
import net.minecraft.ChatFormatting
import net.minecraft.network.chat.ClickEvent
import net.minecraft.network.chat.Component

/** Cloth Config screen; only touch this class after checking Cloth Config is loaded. */
object ConfigScreen {
    fun create(parent: Screen?): Screen {
        val config = ConfigManager.config

        val builder = ConfigBuilder.create()
            .setParentScreen(parent)
            .setTitle(Component.translatable("config.noantifeatures.title"))
            .setSavingRunnable(ConfigManager::save)
            .setAfterInitConsumer(ElyAccountScreen::addOpenButton)
        val entries = builder.entryBuilder()

        val general = builder.getOrCreateCategory(Component.translatable("config.noantifeatures.category.general"))
        if (!Edition.CURRENT.isFull) general.addEntry(entries.startTextDescription(fullVersionNotice()).build())
        general
            .addEntry(
                entries.startBooleanToggle(Component.translatable("config.noantifeatures.enabled"), config.enabled)
                    .setDefaultValue(true)
                    .setTooltip(Component.translatable("config.noantifeatures.enabled.tooltip"))
                    .setSaveConsumer { config.enabled = it }
                    .build(),
            )
            .addEntry(
                entries.startEnumSelector(Component.translatable("config.noantifeatures.profile"), Profile::class.java, config.profile)
                    .setDefaultValue(Profile.AUTO)
                    .setEnumNameProvider { Component.translatable("config.noantifeatures.profile." + it.name.lowercase()) }
                    .setTooltip(Component.translatable("config.noantifeatures.profile.tooltip"))
                    .setSaveConsumer { config.profile = it }
                    .build(),
            )

        for ((category, features) in Features.available().groupBy { it.category }) {
            val tab = builder.getOrCreateCategory(
                Component.translatable("config.noantifeatures.category." + category.name.lowercase()),
            )
            for (feature in features) {
                // Shown next to DEFAULT so you can see what the profile currently picks
                val profileDefault = feature.defaultFor(config.profile, Features.environment)
                tab.addEntry(
                    entries.startEnumSelector(
                        Component.translatable(feature.translationKey),
                        Toggle::class.java,
                        config.features[feature.id] ?: Toggle.DEFAULT,
                    )
                        .setDefaultValue(Toggle.DEFAULT)
                        .setEnumNameProvider {
                            when (it as Toggle) {
                                Toggle.DEFAULT -> Component.translatable(
                                    "config.noantifeatures.toggle.default",
                                    Component.translatable("config.noantifeatures.toggle." + if (profileDefault) "on" else "off"),
                                )
                                else -> Component.translatable("config.noantifeatures.toggle." + it.name.lowercase())
                            }
                        }
                        .setTooltip(Component.translatable(feature.translationKey + ".tooltip"))
                        .setSaveConsumer { config.features[feature.id] = it }
                        .build(),
                )
            }
        }

        return builder.build()
    }

    /** Store editions point to the full (GitHub) version; the link opens with the usual confirmation. */
    private fun fullVersionNotice(): Component {
        val url = Edition.FULL_VERSION_URL
        val link = Component.literal(url).withStyle { style ->
            //? if >=1.21.5 {
            style.withClickEvent(ClickEvent.OpenUrl(java.net.URI.create(url)))
            //?} else {
            /*style.withClickEvent(ClickEvent(ClickEvent.Action.OPEN_URL, url))
            *///?}
                .withColor(ChatFormatting.AQUA)
                .withUnderlined(true)
        }
        return Component.translatable("config.noantifeatures.edition", link)
    }
}
