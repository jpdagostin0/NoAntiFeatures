# Status

## Chat (client)

## Chat (server)

Mod servers: `mixin/server/*` + `server/ServerChat.kt`, `server/StatusAdvertiser.kt`. Paper:
`paper/.../chat/*`. Every flag is read at the moment it acts (live toggle).

| Flag | Mod servers (all 8 nodes) | Paper (1.19.1+) |
|------|---------------------------|-----------------|
| server_strip_signatures | `ServerGamePacketListenerImpl.sendPlayerChatMessage` (1.19.3+) / `ServerPlayer.sendChatMessage` + `sendChatHeader` (1.19.1-1.19.2) send a decorated system message instead; cancelling before vanilla's send also skips the pending-ack tracking | PacketEvents: player chat re-sent as system chat, 1.19.1-1.19.2 headers dropped; while secure profiles are not enforced the client's chat session (1.19.3+) / login key (1.19.1-1.19.2) is dropped so Paper never signs or tracks relayed chat |
| server_no_secure_profile | `DedicatedServer.enforceSecureProfile()` returns false | reflection flips `DedicatedServerProperties.enforceSecureProfile` (re-applied every second, restored on disable); Spigot-named Paper (<1.20.5) resolved through Paper's bundled `META-INF/mappings/reobf.tiny` |
| server_advertise_no_reports | `ServerStatus.CODEC` wrapped at class init (1.19.4+) / Gson `ServerStatus.Serializer` (1.19.2): adds `preventsChatReports: true`, forces `enforcesSecureChat: false` | PacketEvents: status response JSON edited the same way |
| lan_strip_signatures (new, client) | same hooks as server_strip_signatures, for the integrated server (singleplayer opened to LAN) | - |

Paper uses PacketEvents 2.15.0 as a soft-depended plugin (`softdepend: [packetevents]`), not
shaded: PacketEvents is GPL-3.0 and this jar is All-Rights-Reserved, and a separate plugin lets
admins update it for new Minecraft releases without a new NoAntiFeatures jar. Without it,
server_no_secure_profile still works and a warning names the two packet flags. `:paper:runServer`
downloads it.

Verified (dedicated servers, port 25602/25612, status ping script + minecraft-protocol bots):
- Status: flags off -> `enforcesSecureChat: true`, no `preventsChatReports`; defaults -> `false` /
  `true`, on 26.4-fabric/neoforge, 1.21.11-fabric/neoforge, 1.21.1-fabric/neoforge, 1.20.1-fabric,
  1.19.2-fabric, Paper 26.4 and Paper 1.20.4. server_no_secure_profile alone -> `enforcesSecureChat`
  false on 26.4-fabric, Paper 26.4, Paper 1.20.4 (Spigot-mapped path).
- Chat: second bot receives `system_chat` (decorated `chat.type.text`) with strip on and
  `player_chat` with it off, on 1.21.11-fabric/neoforge, 1.21.1-fabric/neoforge, 1.20.1-fabric,
  1.19.2-fabric, Paper 1.20.4, and Paper 26.4 (1.21.11 bot through a temporary ViaBackwards).
  No bot speaks 26.4 for the mod nodes: the handler was confirmed applied to
  `ServerGamePacketListenerImpl` on 26.4-fabric/neoforge by force-loading the class.

Untested / gaps:
- Chat stripping on 26.4 mod servers not exercised end to end; Paper 1.19.1-1.19.2 login-key
  drop and header drop untested; signed clients (online mode) untested: bots are offline/unsigned.
- lan_strip_signatures: compiles, untested in a client.
- Paper: final-field write needs `setAccessible`; a future JDK that forbids final-field mutation
  (JEP 500) would turn server_no_secure_profile into a logged warning.
- Paper with enforce-secure-profile on and server_no_secure_profile off: chat is still converted,
  but Paper keeps tracking the signed messages the client never acknowledges (kick after 4096).
- Config: unquoted `ON`/`OFF` in the YAML are read as booleans by YAML 1.1 and fail to load
  (`Invalid enum constant ... got false`); write `'ON'`/`'OFF'` (config loading issue).

## User API

## Ely.by

## Realms
