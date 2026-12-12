# Status

## Chat (client)

Mixins in `mixin/client/chatreport/`, helpers in `client/chat/`. All nodes build; every target checked
with javap on each node's game jar (NeoForge: patched jars); remapped Fabric jars checked for
intermediary names. Dedicated servers start with the client mixins skipped. Untested in a client.

| Flag | Nodes | How |
|------|-------|-----|
| no_chat_signing | all | 1.19.3+: `ClientPacketListener.setKeyPair` cancelled (no chat session, no ServerboundChatSessionUpdatePacket) and `sendChat`/`sendCommand` skip signing at send time. 1.19.2: `LocalPlayer.signMessage`/`signCommandArguments` return the unsigned placeholders. |
| no_profile_key | all | 1.19.3+: `AccountProfileKeyPairManager.prepareKeyPair` returns no key (no /player/certificates request), no refresh. 1.19.2: `ProfileKeyPairManager` never reads/fetches the key and hands out no public key/signer (nothing sent in the login hello). |
| hide_trust_indicators | all | `GuiMessage.tag()` / `GuiMessage.Line.tag()` return null for the "Not Secure"/"Modified" tags at draw time (also for history). System/filtered tags stay. |
| hide_secure_chat_toast | all | `ToastComponent`/`ToastManager.addToast` drops the `UNSECURE_SERVER_WARNING` system toast. |
| hide_report_button | all | <26: Social Interactions `PlayerEntry` report button hidden + inactive; pause-menu "Player Reporting" relabelled "Social Interactions" (it only opens that screen). 26.4: `PlayerOptionsScreen` laid out without its Report button. |

Gaps and notes:
- Runtime toggles: indicators and toast act immediately; report buttons on the next screen open;
  no_chat_signing turned on mid-session stops signing, but a chat session already sent stays until
  reconnect (a secure-chat server then rejects the unsigned message). Turned off mid-session, signing
  resumes on the next connection.
- no_profile_key on 1.19.2: the key fetch starts while the client boots, so turning the flag off
  only brings the key back after a restart.
- No on-demand/prompt signing modes (No-Chat-Reports style); servers enforcing secure chat refuse
  unsigned chat with their usual message.
- 1.19.2 chat preview (sends typed text to the server) is not touched.
- hide_trust_indicators, 1.21.11/26.4: line wrapping still reserves the few pixels of the hidden
  "Modified" icon (`GuiMessage.splitLines` reads the field); cosmetic only.

## Chat (server)

## User API

Code: `src/main/kotlin/.../userapi/` (AuthServer, UserApiServices, WrappedUserApiService,
FriendsServices) + `mixin/client/UserApiMinecraftMixin`. All decisions are taken per call (runtime toggles).

| Flag | What | Nodes |
|---|---|---|
| ignore_chat_restrictions | adds CHAT/SERVERS/REALMS_ALLOWED, drops CHAT_FRIENDS_ONLY (26.2+) | all 8 |
| bypass_global_ban | empties bannedScopes (multiplayerBan()==null) + isNameBanned()=false (1.20.2+) | all 8 |
| disable_profanity_filter | drops PROFANITY_FILTER_ENABLED | all 8 |
| elyby_stub_services | third-party auth only: attributes/certificates/blocklist/telemetry/reports answered locally; 26.2+ FriendsService stub | all 8 |
| disable_telemetry | TelemetryMixin targets checked (below); wrapper also returns TelemetrySession.DISABLED | all 8 |

- Hooks: `Minecraft.createUserApiService` HEAD (skip remote on Ely.by) + RETURN (wrap);
  `Minecraft.userProperties()` RETURN (filter, 1.20.2+; on 1.19.2/1.20.1 the wrapper's `properties()`
  filters since Minecraft reads it on every call); `isNameBanned` HEAD; 26.2+ `createFriendsService`
  call in `Minecraft.<init>` (@ModifyExpressionValue).
- Detection (`AuthServer.kind` MOJANG/ELYBY/OTHER, logged once): `authlibinjector.*`/`Loki.*` system
  properties (incl. decoded `authlibinjector.yggdrasil.prefetched`), non-Mojang `minecraft.api.*.host`
  properties (Loki sets these), `-javaagent:` jars named authlib-injector/loki (agent arg), agent classes
  on the system class path. ELYBY when a hint contains ely.by or a host from the `elyby:` config URLs.
  Mojang accounts: everything delegated (vanilla) except the three restriction flags.
- Ely.by: no request is sent to these endpoints (Ely.by routes.php has none); OTHER servers are tried
  and failures fall back quietly (OFFLINE_PROPERTIES / null key pair).
- NeoForge 1.21.x builds the UserApiService before mods are constructed (Fabric and NeoForge 26.4 don't);
  until the config is loaded, stubbing is assumed on Ely.by only.
- **elyby plug-in point (26.2+)**: set `FriendsServices.elyby = <Ely.by FriendsService>` at client
  startup. When `elyby_friends` is active it is used for every call (else stub on third-party auth,
  else Mojang's), and `UserApiServices.filter` adds FRIENDS_ENABLED + ACCEPT_FRIEND_INVITES so the
  Friends UI shows. Don't add a second mixin on `createFriendsService`.
- Verified: `./gradlew build` all nodes; javap of every target on all Fabric merged jars and NeoForge
  artifacts (Loom remapped every mixin target to intermediary on <26.1: createUserApiService
  method_31382, userProperties method_55607, isNameBanned method_53518; TelemetryMixin 1.19.2
  sendWorldLoadEvent/onDisconnect method_38730/method_38725, 1.20.1+ createEventSender method_47707);
  harness run of the Kotlin logic against real authlib 13 (26.4 classes) and 3.11 (1.19.2 classes)
  for MOJANG/ELYBY/OTHER detection, filters, runtime toggles, stubs, friends switching; dedicated
  server smoke runs (client mixins are skipped there).
- Untested in a client (compiles, targets verified): all of the above in game.
- Gaps: 1.19.2 logs "Failed to retrieve profile key pair" when no key pair is returned (vanilla does
  the same on Ely.by; ProfileKeyPairManager is no_profile_key's). 26.x signaling
  and presence are only stubbed through FriendsService.

## Ely.by

## Realms
