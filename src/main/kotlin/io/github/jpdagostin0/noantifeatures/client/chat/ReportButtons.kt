package io.github.jpdagostin0.noantifeatures.client.chat

import net.minecraft.client.gui.components.AbstractWidget
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.contents.TranslatableContents

/** hide_report_button helpers shared by the screen mixins. */
object ReportButtons {
    private const val PLAYER_REPORTING_KEY = "menu.playerReporting"
    private const val SOCIAL_INTERACTIONS_KEY = "gui.socialInteractions.title"

    /**
     * The pause menu's "Player Reporting" button only opens the Social Interactions screen (where
     * hiding/muting players also lives), so it keeps working but loses the reporting label.
     */
    @JvmStatic
    fun relabelPauseMenu(children: List<*>) {
        for (child in children) {
            if (child !is AbstractWidget) continue
            val contents = child.message.contents
            if (contents is TranslatableContents && contents.key == PLAYER_REPORTING_KEY) {
                child.message = Component.translatable(SOCIAL_INTERACTIONS_KEY)
            }
        }
    }
}
