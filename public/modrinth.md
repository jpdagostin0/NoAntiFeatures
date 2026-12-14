NoAntiFeatures removes Minecraft's anti-features: telemetry, chat signing and reporting, and account chat restrictions. 

It also adds tweaks for [Ely.by](https://ely.by) accounts. This is only intended for players who bought the game, and does not rewrite any of Minecraft's authentication code.

## **Client**

- **Disable telemetry**: never sends telemetry events to Mojang.
- **Don't sign chat**: sends chat and commands unsigned, so they can't be reported.
- **No profile key**: never fetches or sends your chat signing key.
- **Hide chat trust indicators**: hides the "Not Secure" / "Modified" markers on messages.
- **Hide secure chat warning**: hides the "Chat messages can't be verified" toast.
- **Hide report button**: removes the player report buttons.
- **Ignore chat restrictions**: ignores account flags that disable chat.
- **Disable profanity filter**: ignores the account's profanity filter setting.
- **LAN chat**: relays chat unsigned when your world is opened to LAN.

## **Servers**

- **Strip signatures**: relays player chat as unsigned system messages, so it can't be reported.
- **No secure profile**: lets players without a signing key join.
- **Advertise no reports**: tells clients that read it (NoAntiFeatures, No Chat Reports) that chat can't be reported here.
- **Realm info**: adds a name, description and owner to the server's status, shown by NoAntiFeatures clients that add the server to their Realms menu (type its address into the invite code box).

On Paper, the chat features need [PacketEvents](https://modrinth.com/plugin/packetevents).

## **Ely.by**

- **Stubs services**: answers Mojang-only services (player attributes, certificates, block list, reports) locally instead of failing.
- **Ely.by friends** (26.3+): fills the Friends List with your Ely.by friends.
- **Ely.by Realms**: the Realms menu lists servers your Ely.by friends advertise.
- **Ely.by advertise** (servers): publishes the server in its owner's friends' Realms menu.

Link your Ely.by account from the config screen. *Your password is not stored.*

## Notices

### Network access

Besides what Minecraft itself does, NoAntiFeatures only contacts Ely.by, and only for the Ely.by features:

- **Ely.by Realms** (clients with an Ely.by account linked): opening the Realms menu looks up your friends on `ely.by` and downloads their skins to find advertised servers.
- **Ely.by friends** and the Ely.by account screen: `account.ely.by` for login and token refresh, and `ely.by` for your friends list and friend requests.
- **Ely.by advertise** (servers with a Ely.by account linked): uploads an advertising skin, which encodes the server's address, to the owner's `ely.by` profile.

**On a Mojang account with no Ely.by account linked, NoAntiFeatures contacts nothing.**

### Requirements

- Fabric: [Fabric Language Kotlin](https://modrinth.com/mod/fabric-language-kotlin). [Mod Menu](https://modrinth.com/mod/modmenu) and [Cloth Config](https://modrinth.com/mod/cloth-config) for the config screen.
- NeoForge: [Kotlin for Forge](https://modrinth.com/mod/kotlin-for-forge). [Cloth Config](https://modrinth.com/mod/cloth-config) for the config screen.
- Paper: [PacketEvents](https://modrinth.com/plugin/packetevents) for the chat features.

Without Cloth Config, edit `config/noantifeatures.yml` (`plugins/NoAntiFeatures/config.yml` on Paper).

### Supported Versions

Supported: Fabric 1.19.1 to 26.4, NeoForge 1.20.3 to 26.4, Paper 1.19 to 26.4.

Source code, issues and the full version: [GitHub](https://github.com/jpdagostin0/NoAntiFeatures). License: BSD-2-Clause.
