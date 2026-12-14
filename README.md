# NoAntiFeatures

<img src="src/main/resources/assets/noantifeatures/icon.png" alt="NoAntiFeatures icon" width="128">

[![Modrinth version](https://img.shields.io/modrinth/v/noantifeatures?logo=modrinth&label=Modrinth)](https://modrinth.com/mod/NoAntiFeatures)
[![Modrinth downloads](https://img.shields.io/modrinth/dt/noantifeatures?logo=modrinth&label=downloads)](https://modrinth.com/mod/NoAntiFeatures)
[![Hangar downloads](https://img.shields.io/hangar/dt/NoAntiFeatures?label=Hangar%20downloads)](https://hangar.papermc.io/jpdagostin0/NoAntiFeatures)
[![GitHub release](https://img.shields.io/github/v/release/jpdagostin0/NoAntiFeatures?label=release)](https://github.com/jpdagostin0/NoAntiFeatures/releases/latest)

Download: [Modrinth](https://modrinth.com/mod/NoAntiFeatures) (Fabric, NeoForge, Paper) ·
[Hangar](https://hangar.papermc.io/jpdagostin0/NoAntiFeatures) (Paper) ·
[GitHub releases](https://github.com/jpdagostin0/NoAntiFeatures/releases)

Removes Minecraft's anti-features: telemetry, chat signing and reporting, account restrictions,
and the parts of the game that only work with a Mojang account. Ships as a mod for Fabric and
NeoForge (client and server) and as a Paper plugin.

## Features

Every feature is a flag that can be turned on or off on its own. Flags follow the selected
profile unless set explicitly:

- **Vanilla**: nothing changed.
- **Recommended** (default): everything below except `no_profile_key`.
- **Maximal**: everything.

Flags are checked when they act, so most changes apply without a restart.

### Client

| Flag | What it does |
|------|--------------|
| `disable_telemetry` | Never sends telemetry events to Mojang. |
| `no_chat_signing` | Sends chat and commands unsigned, so messages can't be reported. |
| `no_profile_key` | Never fetches or sends the chat signing key pair. |
| `hide_trust_indicators` | Hides the "Not Secure" / "Modified" markers next to chat messages. |
| `hide_secure_chat_toast` | Hides the "Chat messages can't be verified" toast. |
| `hide_report_button` | Removes the player report buttons (Social Interactions, pause menu, player options). |
| `ignore_chat_restrictions` | Ignores account flags that disable chat. |
| `ignore_multiplayer_restrictions` | Ignores account flags that disable multiplayer or Realms. GitHub edition only. |
| `bypass_global_ban` | Keeps the multiplayer menus usable on a globally banned account (servers can still refuse you). GitHub edition only. |
| `disable_profanity_filter` | Ignores the account's profanity filter setting. |
| `lan_strip_signatures` | Relays chat unsigned when your world is opened to LAN. |

### Servers (Fabric, NeoForge, Paper)

| Flag | What it does |
|------|--------------|
| `server_strip_signatures` | Relays player chat as unsigned system messages, so it can't be reported. |
| `server_no_secure_profile` | Lets players without a signing key join (`enforce-secure-profile` off). |
| `server_advertise_no_reports` | Tells clients in the server list that chat can't be reported here. |
| `server_realm_info` | Adds a name, MOTD and owner to the status response, shown by clients that join the server as a Realm. |

On Paper, `server_strip_signatures`, `server_advertise_no_reports` and `server_realm_info` need the
[PacketEvents](https://modrinth.com/plugin/packetevents) plugin.

### Ely.by

For players on [Ely.by](https://ely.by) accounts (authlib-injector or Loki launchers). Link your
Ely.by site account from the config screen ("Ely.by account..."); only a login token is stored, in
the OS keyring when one is available, never the password.

| Flag | What it does |
|------|--------------|
| `elyby_stub_services` | Answers Mojang-only services (attributes, certificates, blocklist, reports, telemetry) locally instead of failing. |
| `elyby_friends` | Fills the Friends List (26.3+) with your Ely.by friends: list, add, accept, remove, online status. |
| `elyby_realms` | Makes the Realms menu work: lists servers your Ely.by friends advertise (on an Ely.by account, or with one linked), and the invite code box (26.x) accepts a server address. Servers joined this way stay in the list with their live status and players. |
| `elyby_advertise` | (Servers) Publishes the server's address as an advertising skin on the owner's Ely.by profile, so friends see it in their Realms menu. On Paper, link the account from the console with `/noantifeatures elyby link`. |

Joining a server through the Realms invite code box also works on Mojang accounts.

### Network access

Besides what Minecraft itself does, the mod only contacts [Ely.by](https://ely.by), and only for
the Ely.by features:

- `elyby_realms` (clients playing on an Ely.by account, or with an Ely.by account linked): opening
  the Realms menu looks up your friends on `ely.by` and downloads their skins to find advertised
  servers.
- `elyby_friends` and the Ely.by account screen (clients): `account.ely.by` for login and token
  refresh, and `ely.by` for your friends list and friend requests.
- `elyby_advertise` (servers with a linked Ely.by account): uploads the advertising skin to the
  owner's `ely.by` profile.

On a Mojang account with no Ely.by account linked, the mod contacts nothing.

## Editions

| Edition | Where | Differences |
|---------|-------|-------------|
| Full | [GitHub releases](https://github.com/jpdagostin0/NoAntiFeatures/releases) | Everything above. |
| Modrinth | [Modrinth](https://modrinth.com/mod/NoAntiFeatures) | No `ignore_multiplayer_restrictions` or `bypass_global_ban`. |
| Hangar | [Hangar](https://hangar.papermc.io/jpdagostin0/NoAntiFeatures) | Paper plugin without Ely.by support. |

Store editions link to the full version from the config screen and the server log. Build one with
`./gradlew build -Pnaf.edition=modrinth` (or `hangar`); the default is `full`.

## Targets

| Minecraft | Fabric | NeoForge | Java |
|-----------|--------|----------|------|
| 1.19.1–1.19.2 | yes | - | 17 |
| 1.19.3 | yes | - | 17 |
| 1.19.4 | yes | - | 17 |
| 1.20–1.20.1 | yes | - | 17 |
| 1.20.2 | yes | - | 17 |
| 1.20.3–1.20.4 | yes | yes | 17 |
| 1.20.5–1.20.6 | yes | yes | 21 |
| 1.21–1.21.1 | yes | yes | 21 |
| 1.21.2–1.21.3 | yes | yes | 21 |
| 1.21.4 | yes | yes | 21 |
| 1.21.5 | yes | yes | 21 |
| 1.21.6–1.21.8 | yes | yes | 21 |
| 1.21.9–1.21.10 | yes | yes | 21 |
| 1.21.11 | yes | yes | 21 |
| 26.1–26.1.2 | yes | yes | 25 |
| 26.2 | yes | yes | 25 |
| 26.3 | yes | yes | 25 |
| 26.4 | yes | yes | 25 |

NeoForge jars target the last release of each row (1.21 and 1.21.1 both): NeoForge had no stable
builds for the earlier ones. NeoForge 1.20.2 isn't supported.

Paper: one plugin jar built against `paper-api` 1.19.4 (`api-version: 1.19`) for every Paper release since 1.19.

## Layout

```
src/main/kotlin/            mod source for every version/loader (Stonecutter conditional comments)
  .../NoAntiFeatures.kt     loader-independent entry
  .../client/ConfigScreen   Cloth Config screen (both loaders)
  .../fabric/               Fabric entrypoint + Mod Menu integration
  .../neoforge/             NeoForge @Mod + config screen extension point
common/                     plain Kotlin shared by mods and plugin: config model + YAML (Configurate)
paper/                      Paper plugin
versions/<mc>-<loader>/     per-node build output (generated by Stonecutter)
stonecutter.properties.toml mod metadata and per-version dependency pins
build.fabric.gradle.kts     Fabric node build (Loom; remap <26.1, unobfuscated 26.1+)
build.neoforge.gradle.kts   NeoForge node build (ModDevGradle)
```

## Config

YAML everywhere, same schema (`common/.../config/NoAntiFeaturesConfig.kt`):

- Fabric / NeoForge: `config/noantifeatures.yml`
- Paper: `plugins/NoAntiFeatures/config.yml`

In game, the mod is listed by Mod Menu (Fabric) or the NeoForge mod list; the config button uses
Cloth Config when it is installed (optional dependency on both loaders).

Configurate and SnakeYAML are shaded and relocated under `io.github.jpdagostin0.noantifeatures.libs`.

## Building

Gradle runs on JDK 25; per-version JDKs (17/21/25) are provisioned through toolchains.

```
./gradlew build                                  # every node + the Paper plugin
./gradlew :26.4-fabric:build                     # one node
./gradlew :1.21.1-neoforge:runClient             # dev client (run/<node>/)
./gradlew :1.21.11-fabric:runServer              # dev server
./gradlew :paper:build :paper:runServer          # plugin jar, dev Paper server (run/paper/)
./gradlew "Set active project to 1.21.1-neoforge"  # switch the sources/IDE to another node
./gradlew "Reset active project"                 # back to 26.4-fabric; do this before committing
```

Jars: `versions/<node>/build/libs/`, `paper/build/libs/`. `buildAndCollect` copies mod jars into `build/libs/<version>/`.

## Adding a Minecraft version

1. Add `match("<mc>", "fabric", "neoforge")` in `settings.gradle.kts`.
2. Add `["<mc>"]`, `[fabric."<mc>"]` and `[neoforge."<mc>"]` sections in `stonecutter.properties.toml`.
3. Build the node and fix what fails with `//? if` conditions.

## Publishing

Bump `mod.version` in `stonecutter.properties.toml`, push, then run the **Publish** workflow
(Actions tab, `workflow_dispatch`). It builds every node plus the Paper plugin and uploads:

- Modrinth: every mod jar and the Paper plugin (`./gradlew publishMods`)
- Hangar: the Paper plugin (`./gradlew :paper:publishPluginPublicationToHangar`)
- GitHub: tag `v<version>` and a release with all jars

Repository secrets: `MODRINTH_TOKEN` (PAT with create/read/write versions), `HANGAR_TOKEN` (API key
with create_version). Repository variables: `MODRINTH_PROJECT_ID`, and `HANGAR_PROJECT` if the Hangar
slug isn't `NoAntiFeatures`. Hangar non-stable releases go to the `Snapshot` channel.

Store page descriptions live in `public/modrinth.md` and `public/hangar.md`; paste them into the
project pages.

Without `MODRINTH_TOKEN`, `publishMods` is a dry run (set any `MODRINTH_PROJECT_ID` to try it locally).
