NoAntiFeatures removes Minecraft's anti-features: telemetry, chat signing and reporting, and account chat restrictions. It also makes the game work properly on [Ely.by](https://ely.by) accounts. It runs on the client, on Fabric and NeoForge servers, and as a Paper plugin, and each side works without the other.

This is the Modrinth edition. It leaves out two client features that Modrinth's rules don't allow; the [full version is on GitHub](https://github.com/jpdagostin0/NoAntiFeatures/releases/latest). The config screen links to it too.

## Why

Since 1.19 every chat message you send is signed with your account's key, so it can be reported to Mojang and get your account banned from multiplayer, based on messages a server operator selected. NoAntiFeatures stops signing, hides the report buttons and warnings, stops telemetry, and lets servers relay chat in a form that can't be reported.

## Features

Every feature is a flag you can turn on or off. The **Recommended** profile (default) turns on everything except "No profile key"; **Vanilla** turns everything off; **Maximal** turns everything on.

**Client**

- **Disable telemetry**: never sends telemetry events to Mojang.
- **Don't sign chat**: sends chat and commands unsigned, so they can't be reported. Servers that enforce secure chat (the vanilla default) will disconnect you when you chat; turn this off for those servers.
- **No profile key** (Maximal only): never fetches or sends your chat signing key.
- **Hide chat trust indicators**: hides the "Not Secure" / "Modified" markers on messages.
- **Hide secure chat warning**: hides the "Chat messages can't be verified" toast.
- **Hide report button**: removes the player report buttons.
- **Ignore chat restrictions**: ignores account flags that disable chat.
- **Disable profanity filter**: ignores the account's profanity filter setting.
- **LAN chat**: relays chat unsigned when your world is opened to LAN.

**Servers** (Fabric, NeoForge and Paper)

- **Strip signatures**: relays player chat as unsigned system messages, so it can't be reported.
- **No secure profile**: lets players without a signing key join.
- **Advertise no reports**: tells clients that read it (NoAntiFeatures, No Chat Reports) that chat can't be reported here.
- **Realm info**: adds a name, description and owner to the server's status, shown by NoAntiFeatures clients that add the server to their Realms menu (type its address into the invite code box).

On Paper, the chat features need [PacketEvents](https://modrinth.com/plugin/packetevents).

**Ely.by**

For players on Ely.by accounts (authlib-injector or Loki launchers):

- **Stub unsupported services**: answers Mojang-only services (player attributes, certificates, block list, reports) locally instead of failing.
- **Ely.by friends** (26.3+): fills the Friends List with your Ely.by friends.
- **Ely.by Realms**: the Realms menu lists servers your Ely.by friends advertise.
- **Ely.by advertise** (servers): publishes the server in its owner's friends' Realms menu.

Link your Ely.by account from the config screen. Only a login token is stored, in your system keyring when one is available, never your password.

## Network access

Besides what Minecraft itself does, NoAntiFeatures only contacts Ely.by, and only for the Ely.by features:

- **Ely.by Realms** (clients on an Ely.by account, or with an Ely.by account linked): opening the Realms menu looks up your friends on `ely.by` and downloads their skins to find advertised servers.
- **Ely.by friends** and the Ely.by account screen: `account.ely.by` for login and token refresh, and `ely.by` for your friends list and friend requests.
- **Ely.by advertise** (servers with a linked Ely.by account): uploads an advertising skin, which encodes the server's address, to the owner's `ely.by` profile.

On a Mojang account with no Ely.by account linked, NoAntiFeatures contacts nothing.

## Requirements

- Fabric: [Fabric Language Kotlin](https://modrinth.com/mod/fabric-language-kotlin). Optional: [Mod Menu](https://modrinth.com/mod/modmenu) and [Cloth Config](https://modrinth.com/mod/cloth-config) for the config screen.
- NeoForge: [Kotlin for Forge](https://modrinth.com/mod/kotlin-for-forge). Optional: [Cloth Config](https://modrinth.com/mod/cloth-config) for the config screen.
- Paper: nothing. Optional: [PacketEvents](https://modrinth.com/plugin/packetevents) for the chat features.

Without Cloth Config, edit `config/noantifeatures.yml` (`plugins/NoAntiFeatures/config.yml` on Paper).

Supported: Fabric 1.19.1 to 26.4, NeoForge 1.20.3 to 26.4, Paper 1.19 to 26.4.

Source code, issues and the full version: [GitHub](https://github.com/jpdagostin0/NoAntiFeatures). License: BSD-2-Clause.
