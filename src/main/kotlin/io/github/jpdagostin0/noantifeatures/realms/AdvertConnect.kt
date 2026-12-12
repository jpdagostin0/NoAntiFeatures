package io.github.jpdagostin0.noantifeatures.realms

import io.github.jpdagostin0.noantifeatures.advert.Advert
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.ConnectScreen
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.multiplayer.ServerData
import net.minecraft.client.multiplayer.resolver.ServerAddress

/** Joins an advertised server through the normal multiplayer path (SRV lookup, resource pack prompt). */
object AdvertConnect {
    fun connect(parent: Screen, advert: Advert) {
        val minecraft = Minecraft.getInstance()
        val address = advert.hostAndPort
        //? if >=1.20.2 {
        val data = ServerData(advert.name, address, ServerData.Type.OTHER)
        //?} else {
        /*val data = ServerData(advert.name, address, false)
        *///?}
        //? if >=1.20.5 {
        ConnectScreen.startConnecting(parent, minecraft, ServerAddress.parseString(address), data, false, null)
        //?} else if >=1.20 {
        /*ConnectScreen.startConnecting(parent, minecraft, ServerAddress.parseString(address), data, false)
        *///?} else {
        /*ConnectScreen.startConnecting(parent, minecraft, ServerAddress.parseString(address), data)
        *///?}
    }
}
