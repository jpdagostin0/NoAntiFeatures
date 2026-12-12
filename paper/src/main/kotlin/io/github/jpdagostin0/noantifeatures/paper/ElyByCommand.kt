package io.github.jpdagostin0.noantifeatures.paper

import io.github.jpdagostin0.noantifeatures.elyby.ElyAccount
import io.github.jpdagostin0.noantifeatures.elyby.LinkResult
import org.bukkit.command.Command
import org.bukkit.command.CommandSender
import org.bukkit.command.ConsoleCommandSender
import org.bukkit.command.TabExecutor
import org.bukkit.plugin.Plugin

/**
 * `/noantifeatures elyby link <user> <password> [totp]`, `unlink`, `status`.
 * Console only: a password typed by a player would travel through chat (and chat logs/plugins).
 */
class ElyByCommand(private val plugin: Plugin) : TabExecutor {
    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        if (args.isEmpty() || !args[0].equals("elyby", ignoreCase = true)) {
            sender.sendMessage("Usage: /$label elyby <link|unlink|status>")
            return true
        }
        when (args.getOrNull(1)?.lowercase()) {
            "link" -> link(sender, label, args)
            "unlink" -> {
                if (!consoleOnly(sender)) return true
                ElyAccount.unlink()
                sender.sendMessage("Ely.by account unlinked.")
            }
            "status" -> sender.sendMessage(
                if (ElyAccount.isLinked) "An Ely.by account is linked." else "No Ely.by account is linked.",
            )
            else -> sender.sendMessage("Usage: /$label elyby link <user> <password> [totp] | unlink | status")
        }
        return true
    }

    private fun link(sender: CommandSender, label: String, args: Array<out String>) {
        if (!consoleOnly(sender)) return
        if (args.size !in 4..5) {
            sender.sendMessage("Usage: /$label elyby link <user> <password> [totp]")
            return
        }
        val (user, password) = args[2] to args[3]
        val totp = args.getOrNull(4)
        sender.sendMessage("Logging in to Ely.by as $user...")
        plugin.server.scheduler.runTaskAsynchronously(plugin, Runnable {
            val message = when (val result = ElyAccount.link(user, password, totp)) {
                LinkResult.Success -> "Ely.by account $user linked; only a refresh token was stored."
                LinkResult.TotpRequired -> "This account uses 2FA: /$label elyby link $user <password> <code>"
                is LinkResult.Failure -> "Ely.by link failed: ${result.message}"
            }
            plugin.server.scheduler.runTask(plugin, Runnable { sender.sendMessage(message) })
        })
    }

    private fun consoleOnly(sender: CommandSender): Boolean {
        if (sender is ConsoleCommandSender) return true
        sender.sendMessage("For safety this only works from the server console (passwords must not go through chat).")
        return false
    }

    override fun onTabComplete(sender: CommandSender, command: Command, alias: String, args: Array<out String>): List<String> =
        when (args.size) {
            1 -> listOf("elyby")
            2 -> listOf("link", "unlink", "status")
            else -> emptyList()
        }.filter { it.startsWith(args.last(), ignoreCase = true) }
}
