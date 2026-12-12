package io.github.jpdagostin0.noantifeatures.client

import io.github.jpdagostin0.noantifeatures.config.ConfigManager
import io.github.jpdagostin0.noantifeatures.elyby.ElyAccount
import io.github.jpdagostin0.noantifeatures.elyby.LinkResult
import io.github.jpdagostin0.noantifeatures.mixin.client.ScreenInvoker
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.EditBox
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.Style
import net.minecraft.util.FormattedCharSequence
//? if >=1.20 {
import net.minecraft.client.gui.components.StringWidget
//?} else {
/*import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.client.gui.GuiComponent
*///?}
//? if >=1.20 && <1.20.2 {
/*import net.minecraft.client.gui.GuiGraphics
*///?}

/**
 * Link/unlink the Ely.by account: username (or e-mail), password, 2FA code. The password field is
 * masked and cleared after every attempt; only the refresh token is kept (ElyAccount.store).
 * Network calls run off the render thread.
 */
class ElyAccountScreen(private val parent: Screen?) : Screen(Component.translatable("noantifeatures.elyby.title")) {
    private var usernameValue = ConfigManager.config.elyby.username
    private var totpValue = ""
    private var status: Component = linkedStatus()
    private var busy = false
    private var totpRequested = false

    private lateinit var username: EditBox
    private lateinit var password: EditBox
    private lateinit var totp: EditBox

    override fun init() {
        val x = width / 2 - 100
        val top = height / 4

        username = EditBox(font, x, top + 20, 200, 20, Component.translatable("noantifeatures.elyby.username")).apply {
            setMaxLength(128)
            value = usernameValue
            setResponder { usernameValue = it }
        }
        password = EditBox(font, x, top + 46, 200, 20, Component.translatable("noantifeatures.elyby.password")).apply {
            setMaxLength(256)
            mask(this)
        }
        totp = EditBox(font, x, top + 72, 200, 20, Component.translatable("noantifeatures.elyby.totp")).apply {
            setMaxLength(16)
            value = totpValue
            setResponder { totpValue = it }
        }
        //? if >=1.20 {
        username.setHint(Component.translatable("noantifeatures.elyby.username"))
        password.setHint(Component.translatable("noantifeatures.elyby.password"))
        totp.setHint(Component.translatable(if (totpRequested) "noantifeatures.elyby.totp.required" else "noantifeatures.elyby.totp"))
        //?}
        listOf(username, password, totp).forEach {
            it.setEditable(!busy)
            addRenderableWidget(it)
        }

        val link = button(Component.translatable("noantifeatures.elyby.link"), x, top + 100, 98) { link() }
        val unlink = button(Component.translatable("noantifeatures.elyby.unlink"), x + 102, top + 100, 98) { unlink() }
        link.active = !busy
        unlink.active = !busy && ElyAccount.isLinked
        addRenderableWidget(link)
        addRenderableWidget(unlink)
        addRenderableWidget(button(Component.translatable("gui.done"), x, top + 140, 200) { onClose() })

        //? if >=1.20 {
        centered(title, top)
        centered(status, top + 126)
        //?}
        setInitialFocus(if (usernameValue.isEmpty()) username else password)
    }

    //? if >=1.20 {
    private fun centered(text: Component, y: Int) {
        val widget = StringWidget(text, font)
        widget.setX((width - widget.width) / 2)
        widget.setY(y)
        addRenderableWidget(widget)
    }
    //?}

    //? if <1.20 {
    /*override fun render(pose: PoseStack, mouseX: Int, mouseY: Int, partialTick: Float) {
        renderBackground(pose)
        val top = height / 4
        GuiComponent.drawCenteredString(pose, font, title, width / 2, top, 0xFFFFFF)
        GuiComponent.drawCenteredString(pose, font, status, width / 2, top + 126, 0xFFFFFF)
        for ((box, key) in listOf(username to "username", password to "password", totp to "totp")) {
            val label = Component.translatable("noantifeatures.elyby.$key")
            GuiComponent.drawString(pose, font, label, box.x - font.width(label) - 6, box.y + 6, 0xA0A0A0)
        }
        super.render(pose, mouseX, mouseY, partialTick)
    }
    *///?} else if <1.20.2 {
    /*override fun render(graphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
        renderBackground(graphics)
        super.render(graphics, mouseX, mouseY, partialTick)
    }
    *///?}

    private fun link() {
        if (busy) return
        val user = username.value
        val pass = password.value
        val code = totp.value.ifBlank { null }
        password.value = ""
        setStatus(Component.translatable("noantifeatures.elyby.status.working").withStyle(ChatFormatting.GRAY), busy = true)
        Thread({
            val result = ElyAccount.link(user, pass, code)
            Minecraft.getInstance().execute {
                when (result) {
                    LinkResult.Success -> {
                        totpRequested = false
                        totpValue = ""
                        setStatus(linkedStatus(), busy = false)
                    }
                    LinkResult.TotpRequired -> {
                        totpRequested = true
                        setStatus(Component.translatable("noantifeatures.elyby.status.totp").withStyle(ChatFormatting.YELLOW), busy = false)
                    }
                    is LinkResult.Failure -> setStatus(Component.literal(result.message).withStyle(ChatFormatting.RED), busy = false)
                }
            }
        }, "NoAntiFeatures ely.by link").apply { isDaemon = true }.start()
    }

    private fun unlink() {
        if (busy) return
        ElyAccount.unlink()
        usernameValue = ""
        setStatus(linkedStatus(), busy = false)
    }

    private fun setStatus(text: Component, busy: Boolean) {
        status = text
        this.busy = busy
        rebuildWidgets()
    }

    override fun onClose() {
        //? if >=26.1 {
        minecraft.gui.setScreen(parent)
        //?} else
        //minecraft!!.setScreen(parent)
    }

    companion object {
        private fun linkedStatus(): Component =
            if (ElyAccount.isLinked) {
                Component.translatable("noantifeatures.elyby.status.linked", ConfigManager.config.elyby.username.ifEmpty { "?" })
                    .withStyle(ChatFormatting.GREEN)
            } else {
                Component.translatable("noantifeatures.elyby.status.unlinked").withStyle(ChatFormatting.GRAY)
            }

        /** Draws every character as `*`; the real value stays in the box. */
        private fun mask(box: EditBox) {
            //? if >=1.21.11 {
            box.addFormatter { text, _ -> FormattedCharSequence.forward("*".repeat(text.length), Style.EMPTY) }
            //?} else {
            /*box.setFormatter { text, _ -> FormattedCharSequence.forward("*".repeat(text.length), Style.EMPTY) }
            *///?}
        }

        private fun button(text: Component, x: Int, y: Int, width: Int, onPress: () -> Unit): Button =
            //? if >=1.19.3 {
            Button.builder(text) { onPress() }.bounds(x, y, width, 20).build()
            //?} else
            //Button(x, y, width, 20, text) { onPress() }

        /** Adds an "Ely.by account" button to the top-left corner of [screen] (the Cloth Config screen). */
        @JvmStatic
        fun addOpenButton(screen: Screen) {
            val open = button(Component.translatable("noantifeatures.elyby.open"), 6, 6, 100) {
                //? if >=26.1 {
                Minecraft.getInstance().gui.setScreen(ElyAccountScreen(screen))
                //?} else
                //Minecraft.getInstance().setScreen(ElyAccountScreen(screen))
            }
            (screen as ScreenInvoker).`noantifeatures$addRenderableWidget`(open)
        }
    }
}
