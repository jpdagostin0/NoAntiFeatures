NoAntiFeatures removes chat reporting from your server. Player chat is relayed in a form that can't be reported to Mojang, players without a chat signing key can join, and the server list tells clients that chat here can't be reported.

This is the Hangar edition. It leaves out some features; the [full version is on GitHub](https://github.com/jpdagostin0/NoAntiFeatures/releases/latest), and the server log links to it at startup.

## Why

Since 1.19 every chat message is signed with the sender's account key, so other players can report it to Mojang and get the sender banned from multiplayer on every server, based on messages they picked. With signatures stripped, there is nothing to report.

## Features

Every feature is a flag in `plugins/NoAntiFeatures/config.yml`. The **Recommended** profile (default) turns them all on; **Vanilla** turns them all off.

- **Strip signatures** (`server_strip_signatures`): relays player chat as unsigned system messages. Chat looks the same; reports and per-player chat hiding stop working.
- **No secure profile** (`server_no_secure_profile`): lets players without a chat signing key join, like `enforce-secure-profile=false`.
- **Advertise no reports** (`server_advertise_no_reports`): tells clients in the server list that chat can't be reported here, for clients that read it (NoAntiFeatures, No Chat Reports).
- **Realm info** (`server_realm_info`): adds a name, description and owner to the server's status, shown by clients that add the server to their Realms menu with the NoAntiFeatures mod.

Strip signatures, Advertise no reports and Realm info need [PacketEvents](https://modrinth.com/plugin/packetevents). Without it, only No secure profile is active.

## Requirements

Paper 1.19 to 26.4. Optional: PacketEvents.

The plugin doesn't contact any outside service.

There is also a client and Fabric/NeoForge server mod: [GitHub](https://github.com/jpdagostin0/NoAntiFeatures) or [Modrinth](https://modrinth.com/mod/NoAntiFeatures).

Source code and issues: [GitHub](https://github.com/jpdagostin0/NoAntiFeatures). License: BSD-2-Clause.
